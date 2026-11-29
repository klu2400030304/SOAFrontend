package com.certiverify.verification.repository;

import com.certiverify.verification.entity.TrustedKey;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TrustedKeyRepository extends JpaRepository<TrustedKey, Long> {

    Optional<TrustedKey> findByKeyId(String keyId);
}
