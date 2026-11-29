package com.certiverify.verification.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

/** A public key of the Certificate Service. Used to check signatures. */
@Entity
@Table(name = "trusted_keys", uniqueConstraints = @UniqueConstraint(name = "uk_trusted_keys_key_id", columnNames = "key_id"))
public class TrustedKey {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "key_id", nullable = false, length = 64)
    private String keyId;

    @Column(nullable = false, length = 20)
    private String algorithm;

    @Column(name = "public_key", nullable = false, length = 200)
    private String publicKey;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public TrustedKey() {
    }

    public TrustedKey(String keyId, String algorithm, String publicKey) {
        this.keyId = keyId;
        this.algorithm = algorithm;
        this.publicKey = publicKey;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getKeyId() { return keyId; }
    public String getAlgorithm() { return algorithm; }
    public String getPublicKey() { return publicKey; }
    public Instant getCreatedAt() { return createdAt; }
}
