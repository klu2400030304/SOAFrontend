package com.certiverify.verification;

import com.certiverify.verification.crypto.CanonicalCertificate;
import com.certiverify.verification.crypto.Ed25519Keys;
import com.certiverify.verification.dto.VerificationDtos.RegisterRequest;
import com.certiverify.verification.dto.VerificationDtos.RevokeRequest;
import com.certiverify.verification.entity.TrustedCredential;
import com.certiverify.verification.entity.TrustedKey;
import com.certiverify.verification.exception.ApiException;
import com.certiverify.verification.repository.TrustedCredentialRepository;
import com.certiverify.verification.repository.TrustedKeyRepository;
import com.certiverify.verification.repository.VerificationLogRepository;
import com.certiverify.verification.service.VerificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.security.KeyPair;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Unit tests with real Ed25519 keys: VALID, INVALID (unknown / tampered / bad signature), REVOKED. */
class VerificationServiceTest {

    private final Map<String, TrustedCredential> credentialStore = new HashMap<>();
    private final Map<String, TrustedKey> keyStore = new HashMap<>();
    private VerificationService service;
    private KeyPair keyPair;
    private String publicKey;
    private String keyId;

    @BeforeEach
    void setUp() throws Exception {
        TrustedCredentialRepository credentials = mock(TrustedCredentialRepository.class);
        TrustedKeyRepository keys = mock(TrustedKeyRepository.class);
        VerificationLogRepository logs = mock(VerificationLogRepository.class);
        when(credentials.findByCertificateId(anyString()))
                .thenAnswer(inv -> Optional.ofNullable(credentialStore.get((String) inv.getArgument(0))));
        when(credentials.save(any(TrustedCredential.class))).thenAnswer(inv -> {
            TrustedCredential c = inv.getArgument(0);
            credentialStore.put(c.getCertificateId(), c);
            return c;
        });
        when(keys.findByKeyId(anyString()))
                .thenAnswer(inv -> Optional.ofNullable(keyStore.get((String) inv.getArgument(0))));
        when(keys.save(any(TrustedKey.class))).thenAnswer(inv -> {
            TrustedKey k = inv.getArgument(0);
            keyStore.put(k.getKeyId(), k);
            return k;
        });
        service = new VerificationService(credentials, keys, logs);

        keyPair = Ed25519Keys.generate();
        publicKey = Ed25519Keys.encodePublic(keyPair.getPublic());
        keyId = Ed25519Keys.keyId(publicKey);
    }

    private RegisterRequest signed(String certificateId) throws Exception {
        Instant issued = Instant.parse("2026-11-29T10:15:30Z");
        LocalDate date = LocalDate.of(2026, 5, 30);
        String text = CanonicalCertificate.build(certificateId, 100L, "Mahi", "KL University", "B.Tech",
                "Cyber Security", null, date, issued, "CertiVerify Global");
        String signature = Ed25519Keys.sign(keyPair.getPrivate(), text);
        return new RegisterRequest(certificateId, 100L, "Mahi", "KL University", "B.Tech", "Cyber Security",
                null, date, issued, "CertiVerify Global", signature, keyId, publicKey);
    }

    @Test
    void genuineCertificateIsValid() throws Exception {
        service.register(signed("CV-0123456789ABCDEF"));
        var result = service.verify("cv-0123456789abcdef");
        assertThat(result.status()).isEqualTo("VALID");
        assertThat(result.certificate().recipientName()).isEqualTo("Mahi");
    }

    @Test
    void unknownCertificateIsInvalid() {
        var result = service.verify("CV-FFFFFFFFFFFFFFFF");
        assertThat(result.status()).isEqualTo("INVALID");
        assertThat(result.reason()).isEqualTo("NOT_FOUND");
        assertThat(result.certificate()).isNull();
    }

    @Test
    void tamperedRecordIsInvalid() throws Exception {
        service.register(signed("CV-0123456789ABCDEF"));
        credentialStore.get("CV-0123456789ABCDEF").setRecipientName("Somebody Else"); // like editing the database
        var result = service.verify("CV-0123456789ABCDEF");
        assertThat(result.status()).isEqualTo("INVALID");
        assertThat(result.reason()).isEqualTo("SIGNATURE_MISMATCH");
        assertThat(result.certificate()).isNull();
    }

    @Test
    void revokedCertificateIsRevoked() throws Exception {
        service.register(signed("CV-0123456789ABCDEF"));
        service.revoke("CV-0123456789ABCDEF", new RevokeRequest(Instant.now(), "Issued by mistake"));
        var result = service.verify("CV-0123456789ABCDEF");
        assertThat(result.status()).isEqualTo("REVOKED");
        assertThat(result.revocationReason()).isEqualTo("Issued by mistake");
    }

    @Test
    void badSignatureIsNotRegistered() throws Exception {
        RegisterRequest good = signed("CV-0123456789ABCDEF");
        RegisterRequest forged = new RegisterRequest(good.certificateId(), good.applicationId(), "Forged Name",
                good.institutionName(), good.certificateTitle(), good.achievement(), good.description(),
                good.achievementDate(), good.issuedAt(), good.issuer(), good.signature(), good.keyId(),
                good.publicKey());
        assertThatThrownBy(() -> service.register(forged)).isInstanceOf(ApiException.class);
        assertThat(credentialStore).isEmpty();
    }

    @Test
    void wrongKeyIdIsRejected() throws Exception {
        RegisterRequest good = signed("CV-0123456789ABCDEF");
        RegisterRequest wrongKey = new RegisterRequest(good.certificateId(), good.applicationId(),
                good.recipientName(), good.institutionName(), good.certificateTitle(), good.achievement(),
                good.description(), good.achievementDate(), good.issuedAt(), good.issuer(), good.signature(),
                "0000000000000000", good.publicKey());
        assertThatThrownBy(() -> service.register(wrongKey)).isInstanceOf(ApiException.class);
    }

    @Test
    void malformedIdIsInvalid() {
        assertThat(service.verify("hello").status()).isEqualTo("INVALID");
    }
}
