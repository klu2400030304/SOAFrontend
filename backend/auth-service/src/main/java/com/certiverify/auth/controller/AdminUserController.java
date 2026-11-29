package com.certiverify.auth.controller;

import com.certiverify.auth.dto.AuthDtos.RegisterRequest;
import com.certiverify.auth.dto.AuthDtos.StatusUpdateRequest;
import com.certiverify.auth.dto.AuthDtos.UserResponse;
import com.certiverify.auth.dto.PageResponse;
import com.certiverify.auth.entity.Role;
import com.certiverify.auth.security.AuthUser;
import com.certiverify.auth.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** User management. ADMIN only. */
@RestController
@RequestMapping("/auth/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final AuthService authService;

    public AdminUserController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping
    public PageResponse<UserResponse> list(@RequestParam(required = false) Role role,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        return authService.listUsers(role, page, size);
    }

    /** Create another administrator. Only an existing ADMIN can do this. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse createAdmin(@Valid @RequestBody RegisterRequest request) {
        return authService.createAdmin(request);
    }

    @PatchMapping("/{id}/status")
    public UserResponse updateStatus(@AuthenticationPrincipal AuthUser admin, @PathVariable Long id,
                                     @Valid @RequestBody StatusUpdateRequest request) {
        return authService.updateStatus(admin.id(), id, request.status());
    }
}
