package com.certiverify.certificate.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import java.time.Instant;
import java.time.LocalDate;

/** Calls the Verification Service (found in Eureka, load-balanced). */
@FeignClient(name = "VERIFICATION-SERVICE")
public interface VerificationClient {

    @PostMapping("/internal/verifications/register")
    void register(@RequestHeader("X-Internal-Key") String internalKey, @RequestBody RegisterRequest request);

    @PostMapping("/internal/verifications/{certificateId}/revoke")
    void revoke(@RequestHeader("X-Internal-Key") String internalKey,
                @PathVariable("certificateId") String certificateId,
                @RequestBody RevokeRequest request);

    record RegisterRequest(String certificateId, Long applicationId, String recipientName, String institutionName,
                           String certificateTitle, String achievement, String description,
                           LocalDate achievementDate, Instant issuedAt, String issuer, String signature,
                           String keyId, String publicKey) {
    }

    record RevokeRequest(Instant revokedAt, String reason) {
    }
}
