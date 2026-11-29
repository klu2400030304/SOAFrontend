package com.certiverify.verification.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

/** One row per public verification. No IP address or personal data is stored. */
@Entity
@Table(name = "verification_logs", indexes = @Index(name = "idx_logs_certificate_id", columnList = "certificate_id"))
public class VerificationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "certificate_id", nullable = false, length = 40)
    private String certificateId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private VerificationStatus result;

    @Column(nullable = false, length = 40)
    private String reason;

    @Column(name = "checked_at", nullable = false)
    private Instant checkedAt;

    public VerificationLog() {
    }

    public VerificationLog(String certificateId, VerificationStatus result, String reason, Instant checkedAt) {
        this.certificateId = certificateId;
        this.result = result;
        this.reason = reason;
        this.checkedAt = checkedAt;
    }

    public Long getId() { return id; }
    public String getCertificateId() { return certificateId; }
    public VerificationStatus getResult() { return result; }
    public String getReason() { return reason; }
    public Instant getCheckedAt() { return checkedAt; }
}
