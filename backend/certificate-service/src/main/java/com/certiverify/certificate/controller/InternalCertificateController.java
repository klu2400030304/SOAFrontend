package com.certiverify.certificate.controller;

import com.certiverify.certificate.dto.CertificateDtos.IssueRequest;
import com.certiverify.certificate.dto.CertificateDtos.IssuedResponse;
import com.certiverify.certificate.security.InternalKeyGuard;
import com.certiverify.certificate.service.CertificateService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Service-to-service endpoint. Not routed by the API Gateway and protected by the internal key.
 * Only the Application Service calls it, after an ADMIN approved an application.
 */
@RestController
@RequestMapping("/internal/certificates")
public class InternalCertificateController {

    private final CertificateService service;
    private final InternalKeyGuard guard;

    public InternalCertificateController(CertificateService service, InternalKeyGuard guard) {
        this.service = service;
        this.guard = guard;
    }

    @PostMapping("/issue")
    public IssuedResponse issue(@RequestHeader(value = InternalKeyGuard.HEADER, required = false) String key,
                                @Valid @RequestBody IssueRequest request) {
        guard.check(key);
        return service.issue(request);
    }
}
