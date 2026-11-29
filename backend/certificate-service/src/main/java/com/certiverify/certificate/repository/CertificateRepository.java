package com.certiverify.certificate.repository;

import com.certiverify.certificate.entity.Certificate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface CertificateRepository extends JpaRepository<Certificate, Long>, JpaSpecificationExecutor<Certificate> {

    Optional<Certificate> findByCertificateId(String certificateId);

    Optional<Certificate> findByApplicationId(Long applicationId);

    boolean existsByCertificateId(String certificateId);
}
