package com.certiverify.certificate.dto;

import com.certiverify.certificate.entity.Certificate;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;

public final class CertificateDtos {

    private CertificateDtos() {
    }

    /** Sent only by the Application Service, after an ADMIN approved the application. */
    public record IssueRequest(
            @NotNull Long applicationId,
            @NotNull Long institutionId,
            @NotBlank @Size(max = 150) String institutionName,
            @NotBlank @Size(max = 150) String recipientName,
            @NotBlank @Size(max = 150) String certificateTitle,
            @NotBlank @Size(max = 200) String achievement,
            @Size(max = 1000) String description,
            @NotNull LocalDate achievementDate) {
    }

    public record IssuedResponse(String certificateId, String status, String verificationUrl, Instant issuedAt) {
        public static IssuedResponse from(Certificate c) {
            return new IssuedResponse(c.getCertificateId(), c.getStatus().name(), c.getVerificationUrl(),
                    c.getIssuedAt());
        }
    }

    public record RevokeRequest(
            @NotBlank(message = "A reason is required to revoke a certificate")
            @Size(max = 300) String reason) {
    }

    public record CertificateResponse(
            String certificateId, Long applicationId, Long institutionId, String recipientName,
            String institutionName, String certificateTitle, String achievement, String description,
            LocalDate achievementDate, Instant issuedAt, String issuer, String verificationUrl,
            String signature, String keyId, String signatureAlgorithm, String status, Instant revokedAt,
            String revocationReason) {

        public static CertificateResponse from(Certificate c) {
            return new CertificateResponse(c.getCertificateId(), c.getApplicationId(), c.getInstitutionId(),
                    c.getRecipientName(), c.getInstitutionName(), c.getCertificateTitle(), c.getAchievement(),
                    c.getDescription(), c.getAchievementDate(), c.getIssuedAt(), c.getIssuer(),
                    c.getVerificationUrl(), c.getSignature(), c.getKeyId(), "Ed25519", c.getStatus().name(),
                    c.getRevokedAt(), c.getRevocationReason());
        }
    }
}
