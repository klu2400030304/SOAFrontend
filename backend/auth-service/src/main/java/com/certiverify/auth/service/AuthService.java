package com.certiverify.auth.service;

import com.certiverify.auth.dto.AuthDtos.ChangePasswordRequest;
import com.certiverify.auth.dto.AuthDtos.LoginRequest;
import com.certiverify.auth.dto.AuthDtos.LoginResponse;
import com.certiverify.auth.dto.AuthDtos.RegisterRequest;
import com.certiverify.auth.dto.AuthDtos.UserResponse;
import com.certiverify.auth.dto.PageResponse;
import com.certiverify.auth.entity.AccountStatus;
import com.certiverify.auth.entity.Role;
import com.certiverify.auth.entity.User;
import com.certiverify.auth.exception.ApiException;
import com.certiverify.auth.repository.UserRepository;
import com.certiverify.auth.security.JwtService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthService {

    private static final String BAD_LOGIN = "Invalid email or password.";

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    /** Public registration. Always creates an INSTITUTION account - the role is never taken from the request. */
    @Transactional
    public UserResponse registerInstitution(RegisterRequest request) {
        return UserResponse.from(createUser(request.institutionName(), request.email(), request.password(),
                Role.INSTITUTION));
    }

    /** Only called from an ADMIN-protected endpoint. */
    @Transactional
    public UserResponse createAdmin(RegisterRequest request) {
        return UserResponse.from(createUser(request.institutionName(), request.email(), request.password(),
                Role.ADMIN));
    }

    User createUser(String name, String rawEmail, String rawPassword, Role role) {
        String email = normalize(rawEmail);
        if (users.existsByEmail(email)) {
            throw ApiException.conflict("An account with this email already exists.");
        }
        User user = new User(name.trim(), email, passwordEncoder.encode(rawPassword), role);
        return users.save(user);
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        User user = users.findByEmail(normalize(request.email()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, BAD_LOGIN));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, BAD_LOGIN);
        }
        if (user.getStatus() != AccountStatus.ACTIVE) {
            throw ApiException.forbidden("This account is suspended. Please contact the CertiVerify administrator.");
        }
        return new LoginResponse(jwtService.generate(user), "Bearer", jwtService.getExpirationSeconds(),
                UserResponse.from(user));
    }

    @Transactional(readOnly = true)
    public UserResponse getUser(Long id) {
        return UserResponse.from(find(id));
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = find(userId);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw ApiException.badRequest("Current password is incorrect.");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        users.save(user);
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> listUsers(Role role, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        var result = role == null ? users.findAll(pageable) : users.findByRole(role, pageable);
        return PageResponse.of(result, UserResponse::from);
    }

    @Transactional
    public UserResponse updateStatus(Long adminId, Long userId, AccountStatus status) {
        if (adminId.equals(userId)) {
            throw ApiException.badRequest("You cannot change the status of your own account.");
        }
        User user = find(userId);
        user.setStatus(status);
        return UserResponse.from(users.save(user));
    }

    private User find(Long id) {
        return users.findById(id).orElseThrow(() -> ApiException.notFound("User not found."));
    }

    static String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
