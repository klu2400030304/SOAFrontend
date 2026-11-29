package com.certiverify.application;

import com.certiverify.application.client.CertificateClient;
import com.certiverify.application.client.CertificateClient.IssuedCertificate;
import com.certiverify.application.dto.ApplicationDtos.ApplicationRequest;
import com.certiverify.application.entity.ApplicationStatus;
import com.certiverify.application.entity.CertificateApplication;
import com.certiverify.application.exception.ApiException;
import com.certiverify.application.repository.ApplicationRepository;
import com.certiverify.application.security.AuthUser;
import com.certiverify.application.service.ApplicationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.FeignException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit tests for the application workflow (Certificate Service is mocked). */
class ApplicationServiceTest {

    private final AuthUser institution = new AuthUser(10L, "inst@x.com", "KL University", "INSTITUTION");
    private final AuthUser otherInstitution = new AuthUser(11L, "o@x.com", "Other", "INSTITUTION");
    private final AuthUser admin = new AuthUser(1L, "admin@x.com", "Admin", "ADMIN");

    private ApplicationRepository repository;
    private CertificateClient client;
    private ApplicationService service;

    @BeforeEach
    void setUp() {
        repository = mock(ApplicationRepository.class);
        client = mock(CertificateClient.class);
        when(repository.save(any(CertificateApplication.class))).thenAnswer(inv -> inv.getArgument(0));
        service = new ApplicationService(repository, client, new ObjectMapper(), "test-key");
    }

    private CertificateApplication pending() {
        CertificateApplication a = new CertificateApplication();
        a.setId(100L);
        a.setInstitutionId(10L);
        a.setInstitutionName("KL University");
        a.setRecipientName("Mahi");
        a.setCertificateTitle("B.Tech");
        a.setAchievement("Cyber Security");
        a.setAchievementDate(LocalDate.of(2026, 5, 30));
        a.setStatus(ApplicationStatus.PENDING);
        return a;
    }

    @Test
    void submitIsPendingAndOwnerComesFromToken() {
        var request = new ApplicationRequest(" Mahi ", null, "2200001", "B.Tech", "Cyber Security", null,
                LocalDate.of(2026, 5, 30));
        var response = service.submit(institution, request);
        assertThat(response.status()).isEqualTo("PENDING");
        assertThat(response.institutionId()).isEqualTo(10L);
        assertThat(response.institutionName()).isEqualTo("KL University");
        assertThat(response.recipientName()).isEqualTo("Mahi");
    }

    @Test
    void duplicateSubmissionIsConflict() {
        when(repository.existsByInstitutionIdAndRecipientNameIgnoreCaseAndCertificateTitleIgnoreCaseAndAchievementDateAndStatusNot(
                any(), anyString(), anyString(), any(), any())).thenReturn(true);
        var request = new ApplicationRequest("Mahi", null, null, "B.Tech", "CS", null, LocalDate.of(2026, 5, 30));
        assertThatThrownBy(() -> service.submit(institution, request))
                .extracting(e -> ((ApiException) e).getStatus()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void institutionCannotSeeAnotherInstitutionsApplication() {
        when(repository.findById(100L)).thenReturn(Optional.of(pending()));
        assertThat(service.get(institution, 100L).id()).isEqualTo(100L);
        assertThat(service.get(admin, 100L).id()).isEqualTo(100L);
        assertThatThrownBy(() -> service.get(otherInstitution, 100L))
                .extracting(e -> ((ApiException) e).getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void rejectNeedsRemarksAndDoesNotIssue() {
        when(repository.findById(100L)).thenReturn(Optional.of(pending()));
        assertThatThrownBy(() -> service.reject(admin, 100L, " "))
                .extracting(e -> ((ApiException) e).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);

        var rejected = service.reject(admin, 100L, "Wrong course name");
        assertThat(rejected.status()).isEqualTo("REJECTED");
        assertThat(rejected.adminRemarks()).isEqualTo("Wrong course name");
        verify(client, never()).issue(anyString(), any());
    }

    @Test
    void approveIssuesCertificate() {
        when(repository.findById(100L)).thenReturn(Optional.of(pending()));
        when(client.issue(anyString(), any())).thenReturn(
                new IssuedCertificate("CV-0123456789ABCDEF", "ACTIVE", "http://x/verify/CV-0123456789ABCDEF", Instant.now()));

        var result = service.approve(admin, 100L, "Looks good");

        assertThat(result.status()).isEqualTo("CERTIFICATE_ISSUED");
        assertThat(result.certificateId()).isEqualTo("CV-0123456789ABCDEF");
        assertThat(result.reviewedBy()).isEqualTo(1L);
    }

    @Test
    void approveWhenCertificateServiceIsDownStaysApproved() {
        CertificateApplication app = pending();
        when(repository.findById(100L)).thenReturn(Optional.of(app));
        FeignException down = mock(FeignException.class);
        when(down.status()).thenReturn(503);
        when(client.issue(anyString(), any())).thenThrow(down);

        assertThatThrownBy(() -> service.approve(admin, 100L, null))
                .extracting(e -> ((ApiException) e).getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(app.getStatus()).isEqualTo(ApplicationStatus.APPROVED);
        assertThat(app.getCertificateId()).isNull();
        assertThat(app.getIssueError()).contains("not available");
    }

    @Test
    void retryAfterFailureIssuesCertificate() {
        CertificateApplication app = pending();
        app.setStatus(ApplicationStatus.APPROVED);
        app.setIssueError("Certificate Service is not available.");
        when(repository.findById(100L)).thenReturn(Optional.of(app));
        when(client.issue(anyString(), any())).thenReturn(
                new IssuedCertificate("CV-0123456789ABCDEF", "ACTIVE", "u", Instant.now()));

        var result = service.retryIssuance(100L);
        assertThat(result.status()).isEqualTo("CERTIFICATE_ISSUED");
        assertThat(result.issueError()).isNull();
    }

    @Test
    void cannotApproveTwice() {
        CertificateApplication app = pending();
        app.setStatus(ApplicationStatus.CERTIFICATE_ISSUED);
        when(repository.findById(100L)).thenReturn(Optional.of(app));
        assertThatThrownBy(() -> service.approve(admin, 100L, null))
                .extracting(e -> ((ApiException) e).getStatus()).isEqualTo(HttpStatus.CONFLICT);
        verify(client, never()).issue(anyString(), any());
    }
}
