package com.certiverify.application.service;

import com.certiverify.application.client.CertificateClient;
import com.certiverify.application.client.CertificateClient.IssueRequest;
import com.certiverify.application.client.CertificateClient.IssuedCertificate;
import com.certiverify.application.dto.ApplicationDtos.ApplicationRequest;
import com.certiverify.application.dto.ApplicationDtos.ApplicationResponse;
import com.certiverify.application.dto.ApplicationDtos.StatsResponse;
import com.certiverify.application.dto.PageResponse;
import com.certiverify.application.entity.ApplicationStatus;
import com.certiverify.application.entity.CertificateApplication;
import com.certiverify.application.exception.ApiException;
import com.certiverify.application.repository.ApplicationRepository;
import com.certiverify.application.security.AuthUser;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class ApplicationService {

    private static final Logger log = LoggerFactory.getLogger(ApplicationService.class);

    private final ApplicationRepository repository;
    private final CertificateClient certificateClient;
    private final ObjectMapper mapper;
    private final String internalKey;

    public ApplicationService(ApplicationRepository repository, CertificateClient certificateClient,
                              ObjectMapper mapper, @Value("${internal.service-key}") String internalKey) {
        this.repository = repository;
        this.certificateClient = certificateClient;
        this.mapper = mapper;
        this.internalKey = internalKey;
    }

    /* ----------------------------- Institution actions ----------------------------- */

    public ApplicationResponse submit(AuthUser institution, ApplicationRequest request) {
        String recipient = request.recipientName().trim();
        String title = request.certificateTitle().trim();
        if (repository.existsByInstitutionIdAndRecipientNameIgnoreCaseAndCertificateTitleIgnoreCaseAndAchievementDateAndStatusNot(
                institution.id(), recipient, title, request.achievementDate(), ApplicationStatus.REJECTED)) {
            throw ApiException.conflict("An application for this recipient, certificate title and date already exists.");
        }
        CertificateApplication app = new CertificateApplication();
        app.setInstitutionId(institution.id());
        app.setInstitutionName(institution.name());
        app.setRecipientName(recipient);
        app.setRecipientEmail(blankToNull(request.recipientEmail()));
        app.setRecipientIdentifier(blankToNull(request.recipientIdentifier()));
        app.setCertificateTitle(title);
        app.setAchievement(request.achievement().trim());
        app.setDescription(blankToNull(request.description()));
        app.setAchievementDate(request.achievementDate());
        app.setStatus(ApplicationStatus.PENDING);
        return ApplicationResponse.from(repository.save(app));
    }

    public PageResponse<ApplicationResponse> listMine(AuthUser institution, ApplicationStatus status, int page, int size) {
        Pageable pageable = pageable(page, size);
        Page<CertificateApplication> result = status == null
                ? repository.findByInstitutionId(institution.id(), pageable)
                : repository.findByInstitutionIdAndStatus(institution.id(), status, pageable);
        return PageResponse.of(result, ApplicationResponse::from);
    }

    /** Admin sees any application. An institution sees only its own (others look like "not found"). */
    public ApplicationResponse get(AuthUser user, Long id) {
        CertificateApplication app = find(id);
        if (!user.isAdmin() && !app.getInstitutionId().equals(user.id())) {
            throw ApiException.notFound("Application not found.");
        }
        return ApplicationResponse.from(app);
    }

    public StatsResponse stats(AuthUser user) {
        long pending, approved, rejected, issued;
        if (user.isAdmin()) {
            pending = repository.countByStatus(ApplicationStatus.PENDING);
            approved = repository.countByStatus(ApplicationStatus.APPROVED);
            rejected = repository.countByStatus(ApplicationStatus.REJECTED);
            issued = repository.countByStatus(ApplicationStatus.CERTIFICATE_ISSUED);
        } else {
            pending = repository.countByInstitutionIdAndStatus(user.id(), ApplicationStatus.PENDING);
            approved = repository.countByInstitutionIdAndStatus(user.id(), ApplicationStatus.APPROVED);
            rejected = repository.countByInstitutionIdAndStatus(user.id(), ApplicationStatus.REJECTED);
            issued = repository.countByInstitutionIdAndStatus(user.id(), ApplicationStatus.CERTIFICATE_ISSUED);
        }
        return new StatsResponse(pending + approved + rejected + issued, pending, approved, rejected, issued);
    }

    /* -------------------------------- Admin actions -------------------------------- */

    public PageResponse<ApplicationResponse> listAll(ApplicationStatus status, int page, int size) {
        Pageable pageable = pageable(page, size);
        Page<CertificateApplication> result = status == null
                ? repository.findAll(pageable)
                : repository.findByStatus(status, pageable);
        return PageResponse.of(result, ApplicationResponse::from);
    }

    public ApplicationResponse reject(AuthUser admin, Long id, String remarks) {
        if (remarks == null || remarks.isBlank()) {
            throw ApiException.badRequest("Remarks are required when rejecting an application.");
        }
        CertificateApplication app = find(id);
        requireStatus(app, ApplicationStatus.PENDING, "Only PENDING applications can be rejected.");
        app.setStatus(ApplicationStatus.REJECTED);
        app.setAdminRemarks(remarks.trim());
        app.setReviewedBy(admin.id());
        app.setProcessedAt(Instant.now());
        return ApplicationResponse.from(repository.save(app));
    }

    /**
     * Approves the application, then asks the Certificate Service to issue the certificate.
     * The approval is saved first. If issuing fails, the application stays APPROVED with the
     * error message, and the admin can use retry-issuance. No success is faked.
     */
    public ApplicationResponse approve(AuthUser admin, Long id, String remarks) {
        CertificateApplication app = find(id);
        requireStatus(app, ApplicationStatus.PENDING, "Only PENDING applications can be approved.");
        app.setStatus(ApplicationStatus.APPROVED);
        app.setAdminRemarks(remarks == null || remarks.isBlank() ? null : remarks.trim());
        app.setReviewedBy(admin.id());
        app.setProcessedAt(Instant.now());
        app = repository.save(app);
        return issueCertificate(app);
    }

    public ApplicationResponse retryIssuance(Long id) {
        CertificateApplication app = find(id);
        requireStatus(app, ApplicationStatus.APPROVED,
                "Retry is only possible for APPROVED applications whose certificate was not issued.");
        return issueCertificate(app);
    }

    ApplicationResponse issueCertificate(CertificateApplication app) {
        IssueRequest request = new IssueRequest(app.getId(), app.getInstitutionId(), app.getInstitutionName(),
                app.getRecipientName(), app.getCertificateTitle(), app.getAchievement(), app.getDescription(),
                app.getAchievementDate());
        IssuedCertificate issued;
        try {
            issued = certificateClient.issue(internalKey, request);
        } catch (FeignException e) {
            String reason = describe(e);
            log.warn("Certificate issuance failed for application {}: {}", app.getId(), reason);
            app.setIssueError(reason);
            repository.save(app);
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "The application is APPROVED, but the certificate could not be issued: " + reason
                            + " Please use 'Retry issuance' when the service is available.");
        }
        if (issued == null || issued.certificateId() == null) {
            app.setIssueError("Certificate Service returned an empty response.");
            repository.save(app);
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Certificate Service returned an empty response.");
        }
        app.setCertificateId(issued.certificateId());
        app.setStatus(ApplicationStatus.CERTIFICATE_ISSUED);
        app.setIssueError(null);
        return ApplicationResponse.from(repository.save(app));
    }

    /** Makes a short, readable reason from a Feign error (uses the other service's message when there is one). */
    String describe(FeignException e) {
        if (e.status() <= 0 || e.status() == 503) {
            return "Certificate Service is not available.";
        }
        try {
            String body = e.contentUTF8();
            if (body != null && !body.isBlank()) {
                JsonNode node = mapper.readTree(body);
                if (node.hasNonNull("message")) {
                    String message = node.get("message").asText();
                    return message.length() > 250 ? message.substring(0, 250) : message;
                }
            }
        } catch (Exception ignored) {
            // fall through to the generic message
        }
        return "Certificate Service returned an error (HTTP " + e.status() + ").";
    }

    /* ----------------------------------- helpers ----------------------------------- */

    private CertificateApplication find(Long id) {
        return repository.findById(id).orElseThrow(() -> ApiException.notFound("Application not found."));
    }

    private void requireStatus(CertificateApplication app, ApplicationStatus expected, String message) {
        if (app.getStatus() != expected) {
            throw ApiException.conflict(message + " Current status: " + app.getStatus() + ".");
        }
    }

    private static Pageable pageable(int page, int size) {
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
