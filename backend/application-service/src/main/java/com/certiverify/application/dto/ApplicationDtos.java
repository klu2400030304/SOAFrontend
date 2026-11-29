package com.certiverify.application.dto;

import com.certiverify.application.entity.CertificateApplication;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;

public final class ApplicationDtos {

    private ApplicationDtos() {
    }

    /** Sent by an institution. Owner and institution name come from the JWT, not from here. */
    public record ApplicationRequest(
            @NotBlank(message = "Recipient name is required") @Size(max = 150) String recipientName,
            @Email(message = "Recipient email is not valid") @Size(max = 150) String recipientEmail,
            @Size(max = 80) String recipientIdentifier,
            @NotBlank(message = "Certificate title is required") @Size(max = 150) String certificateTitle,
            @NotBlank(message = "Achievement / course is required") @Size(max = 200) String achievement,
            @Size(max = 1000) String description,
            @NotNull(message = "Achievement date is required")
            @PastOrPresent(message = "Achievement date cannot be in the future") LocalDate achievementDate) {
    }

    public record ReviewRequest(@Size(max = 500, message = "Remarks can be at most 500 characters") String remarks) {
    }

    public record ApplicationResponse(
            Long id, Long institutionId, String institutionName, String recipientName, String recipientEmail,
            String recipientIdentifier, String certificateTitle, String achievement, String description,
            LocalDate achievementDate, String status, String adminRemarks, Long reviewedBy, String certificateId,
            String issueError, Instant createdAt, Instant updatedAt, Instant processedAt) {

        public static ApplicationResponse from(CertificateApplication a) {
            return new ApplicationResponse(a.getId(), a.getInstitutionId(), a.getInstitutionName(),
                    a.getRecipientName(), a.getRecipientEmail(), a.getRecipientIdentifier(),
                    a.getCertificateTitle(), a.getAchievement(), a.getDescription(), a.getAchievementDate(),
                    a.getStatus().name(), a.getAdminRemarks(), a.getReviewedBy(), a.getCertificateId(),
                    a.getIssueError(), a.getCreatedAt(), a.getUpdatedAt(), a.getProcessedAt());
        }
    }

    public record StatsResponse(long total, long pending, long approved, long rejected, long certificateIssued) {
    }
}
