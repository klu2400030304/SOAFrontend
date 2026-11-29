package com.certiverify.application.repository;

import com.certiverify.application.entity.ApplicationStatus;
import com.certiverify.application.entity.CertificateApplication;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;

public interface ApplicationRepository extends JpaRepository<CertificateApplication, Long> {

    Page<CertificateApplication> findByInstitutionId(Long institutionId, Pageable pageable);

    Page<CertificateApplication> findByInstitutionIdAndStatus(Long institutionId, ApplicationStatus status,
                                                              Pageable pageable);

    Page<CertificateApplication> findByStatus(ApplicationStatus status, Pageable pageable);

    long countByStatus(ApplicationStatus status);

    long countByInstitutionIdAndStatus(Long institutionId, ApplicationStatus status);

    /** Used to stop the same application being submitted twice (rejected ones do not count). */
    boolean existsByInstitutionIdAndRecipientNameIgnoreCaseAndCertificateTitleIgnoreCaseAndAchievementDateAndStatusNot(
            Long institutionId, String recipientName, String certificateTitle, LocalDate achievementDate,
            ApplicationStatus status);
}
