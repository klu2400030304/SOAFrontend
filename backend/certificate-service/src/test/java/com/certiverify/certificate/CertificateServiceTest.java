package com.certiverify.certificate;

import com.certiverify.certificate.client.VerificationClient;
import com.certiverify.certificate.crypto.Ed25519Keys;
import com.certiverify.certificate.crypto.SigningKeyManager;
import com.certiverify.certificate.dto.CertificateDtos.IssueRequest;
import com.certiverify.certificate.entity.Certificate;
import com.certiverify.certificate.entity.CertificateStatus;
import com.certiverify.certificate.exception.ApiException;
import com.certiverify.certificate.repository.CertificateRepository;
import com.certiverify.certificate.security.AuthUser;
import com.certiverify.certificate.service.CertificateService;
import feign.FeignException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit tests: issuing, real Ed25519 signing, duplicates, failures and revocation. */
class CertificateServiceTest {

    @TempDir
    Path keyDir;

    private CertificateRepository repository;
    private VerificationClient verificationClient;
    private SigningKeyManager keys;
    private CertificateService service;

    private final IssueRequest request = new IssueRequest(100L, 10L, "KL University", "Mahi", "B.Tech",
            "Cyber Security", "First class", LocalDate.of(2026, 5, 30));

    @BeforeEach
    void setUp() throws Exception {
        repository = mock(CertificateRepository.class);
        verificationClient = mock(VerificationClient.class);
        keys = new SigningKeyManager(keyDir.toString());
        when(repository.saveAndFlush(any(Certificate.class))).thenAnswer(inv -> inv.getArgument(0));
        when(repository.save(any(Certificate.class))).thenAnswer(inv -> inv.getArgument(0));
        when(repository.findByApplicationId(100L)).thenReturn(Optional.empty());
        service = new CertificateService(repository, keys, verificationClient, "test-key", "CertiVerify Global",
                "http://localhost:5173/verify");
    }

    @Test
    void issueCreatesSignedCertificateAndRegistersIt() throws Exception {
        var issued = service.issue(request);

        assertThat(issued.certificateId()).matches("^CV-[0-9A-F]{16}$");
        assertThat(issued.verificationUrl()).isEqualTo("http://localhost:5173/verify/" + issued.certificateId());

        ArgumentCaptor<Certificate> saved = ArgumentCaptor.forClass(Certificate.class);
        verify(repository).saveAndFlush(saved.capture());
        Certificate c = saved.getValue();
        assertThat(c.getStatus()).isEqualTo(CertificateStatus.ACTIVE);
        // the signature really verifies with the public key
        var publicKey = Ed25519Keys.decodePublic(keys.getPublicKeyBase64());
        assertThat(Ed25519Keys.verify(publicKey, CertificateService.canonical(c), c.getSignature())).isTrue();
        // and fails when any field is changed
        c.setRecipientName("Someone Else");
        assertThat(Ed25519Keys.verify(publicKey, CertificateService.canonical(c), c.getSignature())).isFalse();

        verify(verificationClient).register(eq("test-key"), any(VerificationClient.RegisterRequest.class));
    }

    @Test
    void sameApplicationReturnsExistingCertificate() {
        Certificate existing = new Certificate();
        existing.setCertificateId("CV-0123456789ABCDEF");
        existing.setStatus(CertificateStatus.ACTIVE);
        when(repository.findByApplicationId(100L)).thenReturn(Optional.of(existing));

        var issued = service.issue(request);

        assertThat(issued.certificateId()).isEqualTo("CV-0123456789ABCDEF");
        verify(repository, never()).saveAndFlush(any());
        verify(verificationClient, never()).register(anyString(), any());
    }

    @Test
    void verificationServiceDownMeansNoCertificate() {
        FeignException down = mock(FeignException.class);
        when(down.status()).thenReturn(503);
        doThrow(down).when(verificationClient).register(anyString(), any());

        assertThatThrownBy(() -> service.issue(request))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY);
        // the RuntimeException makes @Transactional roll back the saved row
    }

    @Test
    void revokeOnceThenConflict() {
        Certificate c = new Certificate();
        c.setCertificateId("CV-0123456789ABCDEF");
        c.setStatus(CertificateStatus.ACTIVE);
        when(repository.findByCertificateId("CV-0123456789ABCDEF")).thenReturn(Optional.of(c));

        var revoked = service.revoke("cv-0123456789abcdef", "Issued by mistake");
        assertThat(revoked.status()).isEqualTo("REVOKED");
        verify(verificationClient).revoke(eq("test-key"), eq("CV-0123456789ABCDEF"), any());

        assertThatThrownBy(() -> service.revoke("CV-0123456789ABCDEF", "again"))
                .extracting(e -> ((ApiException) e).getStatus()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void institutionCannotOpenAnotherInstitutionsCertificate() {
        Certificate c = new Certificate();
        c.setCertificateId("CV-0123456789ABCDEF");
        c.setInstitutionId(10L);
        c.setStatus(CertificateStatus.ACTIVE);
        when(repository.findByCertificateId("CV-0123456789ABCDEF")).thenReturn(Optional.of(c));

        assertThatThrownBy(() -> service.get(new AuthUser(11L, "o@x", "Other", "INSTITUTION"), "CV-0123456789ABCDEF"))
                .extracting(e -> ((ApiException) e).getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(service.get(new AuthUser(1L, "a@x", "Admin", "ADMIN"), "CV-0123456789ABCDEF").certificateId())
                .isEqualTo("CV-0123456789ABCDEF");
    }

    @Test
    void keyIsReusedAfterRestart() throws Exception {
        SigningKeyManager again = new SigningKeyManager(keyDir.toString());
        assertThat(again.getKeyId()).isEqualTo(keys.getKeyId());
        assertThat(again.getPublicKeyBase64()).isEqualTo(keys.getPublicKeyBase64());
    }
}
