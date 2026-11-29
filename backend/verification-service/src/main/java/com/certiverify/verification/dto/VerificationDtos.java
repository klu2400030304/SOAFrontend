package com.certiverify.verification.dto;

import com.certiverify.verification.entity.TrustedCredential;
import com.certiverify.verification.entity.VerificationLog;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;

public final class VerificationDtos {

    private VerificationDtos() {
    }

    /** Sent by the Certificate Service when a certificate is issued. */
    public record RegisterRequest(
            @NotBlank @Size(max = 40) String certificateId,
            @NotNull Long applicationId,
            @NotBlank @Size(max = 150) String recipientName,
            @NotBlank @Size(max = 150) String institutionName,
            @NotBlank @Size(max = 150) String certificateTitle,
            @NotBlank @Size(max = 200) String achievement,
            @Size(max = 1000) String description,
            @NotNull LocalDate achievementDate,
            @NotNull Instant issuedAt,
            @NotBlank @Size(max = 100) String issuer,
            @NotBlank @Size(max = 200) String signature,
            @NotBlank @Size(max = 64) String keyId,
            @NotBlank @Size(max = 200) String publicKey) {
    }

    public record RevokeRequest(@NotNull Instant revokedAt, @NotBlank @Size(max = 300) String reason) {
    }

    /** Only public information. No internal IDs, emails or signature details. */
    public record PublicCertificate(String recipientName, String institutionName, String certificateTitle,
                                    String achievement, String description, LocalDate achievementDate,
                                    Instant issuedAt, String issuer) {
        public static PublicCertificate from(TrustedCredential c) {
            return new PublicCertificate(c.getRecipientName(), c.getInstitutionName(), c.getCertificateTitle(),
                    c.getAchievement(), c.getDescription(), c.getAchievementDate(), c.getIssuedAt(), c.getIssuer());
        }
    }

    public record VerificationResponse(String certificateId, String status, String reason, String message,
                                       Instant checkedAt, PublicCertificate certificate, Instant revokedAt,
                                       String revocationReason) {
    }

    public record LogResponse(Long id, String certificateId, String result, String reason, Instant checkedAt) {
        public static LogResponse from(VerificationLog log) {
            return new LogResponse(log.getId(), log.getCertificateId(), log.getResult().name(), log.getReason(),
                    log.getCheckedAt());
        }
    }

    public record StatsResponse(long total, long valid, long invalid, long revoked) {
    }
}
