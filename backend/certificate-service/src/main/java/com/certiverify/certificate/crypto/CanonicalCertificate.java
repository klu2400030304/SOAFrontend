package com.certiverify.certificate.crypto;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Builds the exact text that is signed. The Verification Service has an identical copy of this
 * class, so both services produce the same text from the same fields.
 *
 * Format (version "CV1"):
 * CV1|certificateId|applicationId|recipientName|institutionName|certificateTitle|achievement|
 *     description|achievementDate|issuedAt|issuer
 *
 * A "\" or "|" inside a value is escaped with "\" so that two different certificates can
 * never produce the same text.
 */
public final class CanonicalCertificate {

    private CanonicalCertificate() {
    }

    public static String build(String certificateId, Long applicationId, String recipientName,
                               String institutionName, String certificateTitle, String achievement,
                               String description, LocalDate achievementDate, Instant issuedAt, String issuer) {
        return String.join("|",
                "CV1",
                esc(certificateId),
                applicationId == null ? "" : applicationId.toString(),
                esc(recipientName),
                esc(institutionName),
                esc(certificateTitle),
                esc(achievement),
                esc(description),
                achievementDate == null ? "" : achievementDate.toString(),
                issuedAt == null ? "" : issuedAt.toString(),
                esc(issuer));
    }

    static String esc(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\").replace("|", "\\|");
    }
}
