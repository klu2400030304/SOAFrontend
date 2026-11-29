package com.certiverify.application.controller;

import com.certiverify.application.dto.ApplicationDtos.ApplicationRequest;
import com.certiverify.application.dto.ApplicationDtos.ApplicationResponse;
import com.certiverify.application.dto.ApplicationDtos.ReviewRequest;
import com.certiverify.application.dto.ApplicationDtos.StatsResponse;
import com.certiverify.application.dto.PageResponse;
import com.certiverify.application.entity.ApplicationStatus;
import com.certiverify.application.security.AuthUser;
import com.certiverify.application.service.ApplicationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/applications")
public class ApplicationController {

    private final ApplicationService service;

    public ApplicationController(ApplicationService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('INSTITUTION')")
    public ApplicationResponse submit(@AuthenticationPrincipal AuthUser user,
                                      @Valid @RequestBody ApplicationRequest request) {
        return service.submit(user, request);
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('INSTITUTION')")
    public PageResponse<ApplicationResponse> mine(@AuthenticationPrincipal AuthUser user,
                                                  @RequestParam(required = false) ApplicationStatus status,
                                                  @RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "10") int size) {
        return service.listMine(user, status, page, size);
    }

    @GetMapping("/stats")
    public StatsResponse stats(@AuthenticationPrincipal AuthUser user) {
        return service.stats(user);
    }

    @GetMapping("/{id}")
    public ApplicationResponse get(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return service.get(user, id);
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public PageResponse<ApplicationResponse> all(@RequestParam(required = false) ApplicationStatus status,
                                                 @RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "10") int size) {
        return service.listAll(status, page, size);
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    public ApplicationResponse approve(@AuthenticationPrincipal AuthUser admin, @PathVariable Long id,
                                       @Valid @RequestBody(required = false) ReviewRequest request) {
        return service.approve(admin, id, request == null ? null : request.remarks());
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasRole('ADMIN')")
    public ApplicationResponse reject(@AuthenticationPrincipal AuthUser admin, @PathVariable Long id,
                                      @Valid @RequestBody ReviewRequest request) {
        return service.reject(admin, id, request.remarks());
    }

    @PostMapping("/{id}/retry-issuance")
    @PreAuthorize("hasRole('ADMIN')")
    public ApplicationResponse retry(@PathVariable Long id) {
        return service.retryIssuance(id);
    }
}
