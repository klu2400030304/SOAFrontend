package com.certiverify.application.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Calls the Certificate Service. "CERTIFICATE-SERVICE" is looked up in Eureka and
 * load-balanced across all running instances.
 */
@FeignClient(name = "CERTIFICATE-SERVICE")
public interface CertificateClient {

    @PostMapping("/internal/certificates/issue")
    IssuedCertificate issue(@RequestHeader("X-Internal-Key") String internalKey,
                            @RequestBody IssueRequest request);

    record IssueRequest(Long applicationId, Long institutionId, String institutionName, String recipientName,
                        String certificateTitle, String achievement, String description,
                        LocalDate achievementDate) {
    }

    record IssuedCertificate(String certificateId, String status, String verificationUrl, Instant issuedAt) {
    }
}
