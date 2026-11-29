package com.certiverify.certificate.service;

import com.certiverify.certificate.client.VerificationClient;
import com.certiverify.certificate.crypto.CanonicalCertificate;
import com.certiverify.certificate.crypto.SigningKeyManager;
import com.certiverify.certificate.dto.CertificateDtos.CertificateResponse;
import com.certiverify.certificate.dto.CertificateDtos.IssueRequest;
import com.certiverify.certificate.dto.CertificateDtos.IssuedResponse;
import com.certiverify.certificate.dto.PageResponse;
import com.certiverify.certificate.entity.Certificate;
import com.certiverify.certificate.entity.CertificateStatus;
import com.certiverify.certificate.exception.ApiException;
import com.certiverify.certificate.repository.CertificateRepository;
import com.certiverify.certificate.security.AuthUser;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.Locale;

@Service
public class CertificateService {

    private static final Logger log = LoggerFactory.getLogger(CertificateService.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final CertificateRepository repository;
    private final SigningKeyManager keys;
    private final VerificationClient verificationClient;
    private final String internalKey;
    private final String issuer;
    private final String verifyBaseUrl;

    public CertificateService(CertificateRepository repository, SigningKeyManager keys,
                              VerificationClient verificationClient,
                              @Value("${internal.service-key}") String internalKey,
                              @Value("${certificate.issuer}") String issuer,
                              @Value("${certificate.verify-base-url}") String verifyBaseUrl) {
        this.repository = repository;
        this.keys = keys;
        this.verificationClient = verificationClient;
        this.internalKey = internalKey;
        this.issuer = issuer;
        this.verifyBaseUrl = verifyBaseUrl.endsWith("/") ? verifyBaseUrl : verifyBaseUrl + "/";
    }

    /**
     * Issues and signs a certificate for an approved application.
     * All-or-nothing: if the Verification Service cannot register it, the transaction is rolled
     * back and no certificate is saved. Calling this again for the same application returns the
     * existing certificate (no duplicates).
     */
    @Transactional
    public IssuedResponse issue(IssueRequest request) {
        var existing = repository.findByApplicationId(request.applicationId());
        if (existing.isPresent()) {
            log.info("Application {} already has certificate {}", request.applicationId(),
                    existing.get().getCertificateId());
            return IssuedResponse.from(existing.get());
        }

        Certificate c = new Certificate();
        c.setCertificateId(newCertificateId());
        c.setApplicationId(request.applicationId());
        c.setInstitutionId(request.institutionId());
        c.setInstitutionName(request.institutionName().trim());
        c.setRecipientName(request.recipientName().trim());
        c.setCertificateTitle(request.certificateTitle().trim());
        c.setAchievement(request.achievement().trim());
        c.setDescription(request.description() == null || request.description().isBlank()
                ? null : request.description().trim());
        c.setAchievementDate(request.achievementDate());
        c.setIssuedAt(Instant.now().truncatedTo(ChronoUnit.SECONDS));
        c.setIssuer(issuer);
        c.setVerificationUrl(verifyBaseUrl + c.getCertificateId());
        c.setStatus(CertificateStatus.ACTIVE);
        c.setKeyId(keys.getKeyId());
        c.setSignature(keys.sign(canonical(c)));
        repository.saveAndFlush(c);

        try {
            verificationClient.register(internalKey, new VerificationClient.RegisterRequest(
                    c.getCertificateId(), c.getApplicationId(), c.getRecipientName(), c.getInstitutionName(),
                    c.getCertificateTitle(), c.getAchievement(), c.getDescription(), c.getAchievementDate(),
                    c.getIssuedAt(), c.getIssuer(), c.getSignature(), c.getKeyId(), keys.getPublicKeyBase64()));
        } catch (FeignException e) {
            log.warn("Verification Service registration failed for {}: HTTP {}", c.getCertificateId(), e.status());
            throw new ApiException(HttpStatus.BAD_GATEWAY,
                    "Verification Service is not available, so the certificate was not issued.");
        }
        log.info("Issued certificate {} for application {}", c.getCertificateId(), c.getApplicationId());
        return IssuedResponse.from(c);
    }

    public static String canonical(Certificate c) {
        return CanonicalCertificate.build(c.getCertificateId(), c.getApplicationId(), c.getRecipientName(),
                c.getInstitutionName(), c.getCertificateTitle(), c.getAchievement(), c.getDescription(),
                c.getAchievementDate(), c.getIssuedAt(), c.getIssuer());
    }

    @Transactional(readOnly = true)
    public CertificateResponse get(AuthUser user, String certificateId) {
        return CertificateResponse.from(findVisible(user, certificateId));
    }

    @Transactional(readOnly = true)
    public String verificationUrl(AuthUser user, String certificateId) {
        return findVisible(user, certificateId).getVerificationUrl();
    }

    /** Institutions get only their own certificates. Admins get all. */
    @Transactional(readOnly = true)
    public PageResponse<CertificateResponse> list(AuthUser user, String q, CertificateStatus status,
                                                  int page, int size) {
        Specification<Certificate> spec = (root, query, cb) -> cb.conjunction();
        if (!user.isAdmin()) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("institutionId"), user.id()));
        }
        if (status != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), status));
        }
        if (q != null && !q.isBlank()) {
            String like = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.<String>get("certificateId")), like),
                    cb.like(cb.lower(root.<String>get("recipientName")), like),
                    cb.like(cb.lower(root.<String>get("certificateTitle")), like),
                    cb.like(cb.lower(root.<String>get("institutionName")), like)));
        }
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "issuedAt"));
        return PageResponse.of(repository.findAll(spec, pageable), CertificateResponse::from);
    }

    /** ADMIN only. The Verification Service must accept the revocation, otherwise nothing changes. */
    @Transactional
    public CertificateResponse revoke(String certificateId, String reason) {
        Certificate c = repository.findByCertificateId(normalize(certificateId))
                .orElseThrow(() -> ApiException.notFound("Certificate not found."));
        if (c.getStatus() == CertificateStatus.REVOKED) {
            throw ApiException.conflict("This certificate is already revoked.");
        }
        c.setStatus(CertificateStatus.REVOKED);
        c.setRevokedAt(Instant.now().truncatedTo(ChronoUnit.SECONDS));
        c.setRevocationReason(reason.trim());
        repository.save(c);
        try {
            verificationClient.revoke(internalKey, c.getCertificateId(),
                    new VerificationClient.RevokeRequest(c.getRevokedAt(), c.getRevocationReason()));
        } catch (FeignException e) {
            log.warn("Verification Service revoke failed for {}: HTTP {}", c.getCertificateId(), e.status());
            throw new ApiException(HttpStatus.BAD_GATEWAY,
                    "Verification Service is not available, so the certificate was not revoked. Try again.");
        }
        return CertificateResponse.from(c);
    }

    private Certificate findVisible(AuthUser user, String certificateId) {
        Certificate c = repository.findByCertificateId(normalize(certificateId))
                .orElseThrow(() -> ApiException.notFound("Certificate not found."));
        if (!user.isAdmin() && !c.getInstitutionId().equals(user.id())) {
            throw ApiException.notFound("Certificate not found.");
        }
        return c;
    }

    private String newCertificateId() {
        String id;
        do {
            byte[] bytes = new byte[8];
            RANDOM.nextBytes(bytes);
            id = "CV-" + HexFormat.of().withUpperCase().formatHex(bytes);
        } while (repository.existsByCertificateId(id));
        return id;
    }

    private static String normalize(String certificateId) {
        return certificateId == null ? "" : certificateId.trim().toUpperCase(Locale.ROOT);
    }
}
