package com.certiverify.verification.repository;

import com.certiverify.verification.entity.TrustedCredential;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TrustedCredentialRepository extends JpaRepository<TrustedCredential, Long> {

    Optional<TrustedCredential> findByCertificateId(String certificateId);
}
