package com.certiverify.auth.controller;

import com.certiverify.auth.dto.AuthDtos.ChangePasswordRequest;
import com.certiverify.auth.dto.AuthDtos.LoginRequest;
import com.certiverify.auth.dto.AuthDtos.LoginResponse;
import com.certiverify.auth.dto.AuthDtos.MessageResponse;
import com.certiverify.auth.dto.AuthDtos.RegisterRequest;
import com.certiverify.auth.dto.AuthDtos.UserResponse;
import com.certiverify.auth.security.AuthUser;
import com.certiverify.auth.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /** Public. Creates an INSTITUTION account only. */
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.registerInstitution(request);
    }

    /** Public. Returns a JWT. */
    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal AuthUser user) {
        return authService.getUser(user.id());
    }

    @PutMapping("/me/password")
    public MessageResponse changePassword(@AuthenticationPrincipal AuthUser user,
                                          @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(user.id(), request);
        return new MessageResponse("Password changed successfully.");
    }
}
