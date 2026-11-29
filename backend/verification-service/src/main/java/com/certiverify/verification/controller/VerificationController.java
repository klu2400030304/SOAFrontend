package com.certiverify.verification.controller;

import com.certiverify.verification.dto.PageResponse;
import com.certiverify.verification.dto.VerificationDtos.LogResponse;
import com.certiverify.verification.dto.VerificationDtos.StatsResponse;
import com.certiverify.verification.dto.VerificationDtos.VerificationResponse;
import com.certiverify.verification.service.VerificationService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class VerificationController {

    private final VerificationService service;

    public VerificationController(VerificationService service) {
        this.service = service;
    }

    /** PUBLIC - no login needed. Always answers 200 with VALID, INVALID or REVOKED. */
    @GetMapping("/verify/{certificateId}")
    public VerificationResponse verify(@PathVariable String certificateId) {
        return service.verify(certificateId);
    }

    @GetMapping("/verifications/logs")
    @PreAuthorize("hasRole('ADMIN')")
    public PageResponse<LogResponse> logs(@RequestParam(defaultValue = "0") int page,
                                          @RequestParam(defaultValue = "20") int size) {
        return service.logs(page, size);
    }

    @GetMapping("/verifications/stats")
    @PreAuthorize("hasRole('ADMIN')")
    public StatsResponse stats() {
        return service.stats();
    }
}
