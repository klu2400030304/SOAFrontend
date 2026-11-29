package com.certiverify.verification.controller;

import com.certiverify.verification.dto.VerificationDtos.RegisterRequest;
import com.certiverify.verification.dto.VerificationDtos.RevokeRequest;
import com.certiverify.verification.security.InternalKeyGuard;
import com.certiverify.verification.service.VerificationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Called only by the Certificate Service. Not routed by the gateway; needs the internal key. */
@RestController
@RequestMapping("/internal/verifications")
public class InternalVerificationController {

    private final VerificationService service;
    private final InternalKeyGuard guard;

    public InternalVerificationController(VerificationService service, InternalKeyGuard guard) {
        this.service = service;
        this.guard = guard;
    }

    @PostMapping("/register")
    public ResponseEntity<Void> register(@RequestHeader(value = InternalKeyGuard.HEADER, required = false) String key,
                                         @Valid @RequestBody RegisterRequest request) {
        guard.check(key);
        service.register(request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{certificateId}/revoke")
    public ResponseEntity<Void> revoke(@RequestHeader(value = InternalKeyGuard.HEADER, required = false) String key,
                                       @PathVariable String certificateId,
                                       @Valid @RequestBody RevokeRequest request) {
        guard.check(key);
        service.revoke(certificateId, request);
        return ResponseEntity.noContent().build();
    }
}
