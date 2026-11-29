package com.certiverify.certificate.controller;

import com.certiverify.certificate.dto.CertificateDtos.CertificateResponse;
import com.certiverify.certificate.dto.CertificateDtos.RevokeRequest;
import com.certiverify.certificate.dto.PageResponse;
import com.certiverify.certificate.entity.CertificateStatus;
import com.certiverify.certificate.security.AuthUser;
import com.certiverify.certificate.service.CertificateService;
import com.certiverify.certificate.service.QrCodeService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/certificates")
public class CertificateController {

    private final CertificateService service;
    private final QrCodeService qrCodeService;

    public CertificateController(CertificateService service, QrCodeService qrCodeService) {
        this.service = service;
        this.qrCodeService = qrCodeService;
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('INSTITUTION')")
    public PageResponse<CertificateResponse> mine(@AuthenticationPrincipal AuthUser user,
                                                  @RequestParam(required = false) String q,
                                                  @RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "12") int size) {
        return service.list(user, q, null, page, size);
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public PageResponse<CertificateResponse> all(@AuthenticationPrincipal AuthUser user,
                                                 @RequestParam(required = false) String q,
                                                 @RequestParam(required = false) CertificateStatus status,
                                                 @RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "12") int size) {
        return service.list(user, q, status, page, size);
    }

    /** Owner institution or ADMIN. */
    @GetMapping("/{certificateId}")
    public CertificateResponse get(@AuthenticationPrincipal AuthUser user, @PathVariable String certificateId) {
        return service.get(user, certificateId);
    }

    /** PNG QR code that opens the public verification page. Owner institution or ADMIN. */
    @GetMapping(value = "/{certificateId}/qr", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> qr(@AuthenticationPrincipal AuthUser user, @PathVariable String certificateId,
                                     @RequestParam(defaultValue = "300") int size) {
        int safeSize = Math.min(Math.max(size, 120), 800);
        byte[] png = qrCodeService.png(service.verificationUrl(user, certificateId), safeSize);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.IMAGE_PNG).body(png);
    }

    @PostMapping("/{certificateId}/revoke")
    @PreAuthorize("hasRole('ADMIN')")
    public CertificateResponse revoke(@PathVariable String certificateId, @Valid @RequestBody RevokeRequest request) {
        return service.revoke(certificateId, request.reason());
    }
}
