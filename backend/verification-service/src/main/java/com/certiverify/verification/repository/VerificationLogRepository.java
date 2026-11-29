package com.certiverify.verification.repository;

import com.certiverify.verification.entity.VerificationLog;
import com.certiverify.verification.entity.VerificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VerificationLogRepository extends JpaRepository<VerificationLog, Long> {

    long countByResult(VerificationStatus result);
}
