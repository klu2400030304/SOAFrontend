package com.certiverify.verification.service;

import com.certiverify.verification.crypto.CanonicalCertificate;
import com.certiverify.verification.crypto.Ed25519Keys;
import com.certiverify.verification.dto.PageResponse;
import com.certiverify.verification.dto.VerificationDtos.LogResponse;
import com.certiverify.verification.dto.VerificationDtos.PublicCertificate;
import com.certiverify.verification.dto.VerificationDtos.RegisterRequest;
import com.certiverify.verification.dto.VerificationDtos.RevokeRequest;
import com.certiverify.verification.dto.VerificationDtos.StatsResponse;
import com.certiverify.verification.dto.VerificationDtos.VerificationResponse;
import com.certiverify.verification.entity.TrustedCredential;
import com.certiverify.verification.entity.TrustedKey;
import com.certiverify.verification.entity.VerificationLog;
import com.certiverify.verification.entity.VerificationStatus;
import com.certiverify.verification.exception.ApiException;
import com.certiverify.verification.repository.TrustedCredentialRepository;
import com.certiverify.verification.repository.TrustedKeyRepository;
import com.certiverify.verification.repository.VerificationLogRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.GeneralSecurityException;
import java.security.PublicKey;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

@Service
public class VerificationService {

    private static final Pattern ID_FORMAT = Pattern.compile("^CV-[0-9A-F]{16}$");

    private final TrustedCredentialRepository credentials;
    private final TrustedKeyRepository keys;
    private final VerificationLogRepository logs;

    public VerificationService(TrustedCredentialRepository credentials, TrustedKeyRepository keys,
                               VerificationLogRepository logs) {
        this.credentials = credentials;
        this.keys = keys;
        this.logs = logs;
    }

    /* ------------------------- Internal: called by Certificate Service ------------------------- */

    /**
     * Stores the trusted copy of a newly issued certificate.
     * The signature is checked before saving, so a broken record can never be stored as trusted.
     */
    @Transactional
    public void register(RegisterRequest r) {
        String certificateId = normalize(r.certificateId());
        String expectedKeyId;
        try {
            expectedKeyId = Ed25519Keys.keyId(r.publicKey());
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("Public key is not valid Base64.");
        }
        if (!expectedKeyId.equals(r.keyId())) {
            throw ApiException.badRequest("Key ID does not match the public key.");
        }
        Optional<TrustedKey> knownKey = keys.findByKeyId(r.keyId());
        if (knownKey.isPresent() && !knownKey.get().getPublicKey().equals(r.publicKey())) {
            throw ApiException.conflict("A different public key is already registered with this key ID.");
        }

        TrustedCredential c = new TrustedCredential();
        c.setCertificateId(certificateId);
        c.setApplicationId(r.applicationId());
        c.setRecipientName(r.recipientName());
        c.setInstitutionName(r.institutionName());
        c.setCertificateTitle(r.certificateTitle());
        c.setAchievement(r.achievement());
        c.setDescription(r.description());
        c.setAchievementDate(r.achievementDate());
        c.setIssuedAt(r.issuedAt());
        c.setIssuer(r.issuer());
        c.setSignature(r.signature());
        c.setKeyId(r.keyId());
        c.setStatus("ACTIVE");

        if (!signatureValid(c, r.publicKey())) {
            throw ApiException.badRequest("The certificate signature is not valid. It was not registered.");
        }

        Optional<TrustedCredential> existing = credentials.findByCertificateId(certificateId);
        if (existing.isPresent()) {
            if (existing.get().getSignature().equals(r.signature())) {
                return; // same certificate sent again - nothing to do
            }
            throw ApiException.conflict("A different certificate is already registered with this ID.");
        }
        if (knownKey.isEmpty()) {
            keys.save(new TrustedKey(r.keyId(), Ed25519Keys.ALGORITHM, r.publicKey()));
        }
        credentials.save(c);
    }

    @Transactional
    public void revoke(String certificateId, RevokeRequest request) {
        TrustedCredential c = credentials.findByCertificateId(normalize(certificateId))
                .orElseThrow(() -> ApiException.notFound("Certificate is not registered."));
        c.setStatus("REVOKED");
        c.setRevokedAt(request.revokedAt());
        c.setRevocationReason(request.reason());
        credentials.save(c);
    }

    /* ------------------------------------ Public verification ------------------------------------ */

    /**
     * 1. find the trusted copy  2. rebuild the signed text  3. check the Ed25519 signature
     * 4. check revocation. Data from the person verifying is never trusted.
     */
    @Transactional
    public VerificationResponse verify(String rawId) {
        String certificateId = normalize(rawId);
        Instant now = Instant.now();

        if (!ID_FORMAT.matcher(certificateId).matches()) {
            return result(certificateId, VerificationStatus.INVALID, "NOT_FOUND",
                    "This is not a valid CertiVerify certificate ID.", now, null);
        }
        Optional<TrustedCredential> found = credentials.findByCertificateId(certificateId);
        if (found.isEmpty()) {
            return result(certificateId, VerificationStatus.INVALID, "NOT_FOUND",
                    "No certificate with this ID was issued by CertiVerify.", now, null);
        }
        TrustedCredential c = found.get();
        Optional<TrustedKey> key = keys.findByKeyId(c.getKeyId());
        if (key.isEmpty() || !signatureValid(c, key.get().getPublicKey())) {
            return result(certificateId, VerificationStatus.INVALID, "SIGNATURE_MISMATCH",
                    "The digital signature does not match. This certificate record may have been changed.", now, null);
        }
        if ("REVOKED".equals(c.getStatus())) {
            return result(certificateId, VerificationStatus.REVOKED, "REVOKED",
                    "This certificate was genuine but has been revoked by CertiVerify.", now, c);
        }
        return result(certificateId, VerificationStatus.VALID, "SIGNATURE_VALID",
                "This certificate is authentic and has not been changed.", now, c);
    }

    boolean signatureValid(TrustedCredential c, String publicKeyBase64) {
        try {
            PublicKey publicKey = Ed25519Keys.decodePublic(publicKeyBase64);
            String text = CanonicalCertificate.build(c.getCertificateId(), c.getApplicationId(), c.getRecipientName(),
                    c.getInstitutionName(), c.getCertificateTitle(), c.getAchievement(), c.getDescription(),
                    c.getAchievementDate(), c.getIssuedAt(), c.getIssuer());
            return Ed25519Keys.verify(publicKey, text, c.getSignature());
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            return false;
        }
    }

    private VerificationResponse result(String certificateId, VerificationStatus status, String reason,
                                        String message, Instant now, TrustedCredential c) {
        String logId = certificateId.length() > 40 ? certificateId.substring(0, 40) : certificateId;
        if (!logId.isEmpty()) {
            logs.save(new VerificationLog(logId, status, reason, now));
        }
        return new VerificationResponse(certificateId, status.name(), reason, message, now,
                c == null ? null : PublicCertificate.from(c),
                c == null ? null : c.getRevokedAt(),
                c == null ? null : c.getRevocationReason());
    }

    /* ------------------------------------------- Admin ------------------------------------------- */

    @Transactional(readOnly = true)
    public PageResponse<LogResponse> logs(int page, int size) {
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "checkedAt"));
        return PageResponse.of(logs.findAll(pageable), LogResponse::from);
    }

    @Transactional(readOnly = true)
    public StatsResponse stats() {
        long valid = logs.countByResult(VerificationStatus.VALID);
        long invalid = logs.countByResult(VerificationStatus.INVALID);
        long revoked = logs.countByResult(VerificationStatus.REVOKED);
        return new StatsResponse(valid + invalid + revoked, valid, invalid, revoked);
    }

    private static String normalize(String id) {
        return id == null ? "" : id.trim().toUpperCase(Locale.ROOT);
    }
}
