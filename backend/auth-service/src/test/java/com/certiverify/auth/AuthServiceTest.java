package com.certiverify.auth;

import com.certiverify.auth.dto.AuthDtos.LoginRequest;
import com.certiverify.auth.dto.AuthDtos.RegisterRequest;
import com.certiverify.auth.entity.AccountStatus;
import com.certiverify.auth.entity.Role;
import com.certiverify.auth.entity.User;
import com.certiverify.auth.exception.ApiException;
import com.certiverify.auth.repository.UserRepository;
import com.certiverify.auth.security.AuthUser;
import com.certiverify.auth.security.JwtService;
import com.certiverify.auth.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit tests: registration rules, password hashing, login rules and JWT. */
class AuthServiceTest {

    private static final String SECRET = "unit-test-secret-unit-test-secret-unit-test-secret-1234";

    private UserRepository users;
    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private final JwtService jwt = new JwtService(SECRET, 60);
    private AuthService service;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        when(users.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(5L);
            return u;
        });
        service = new AuthService(users, encoder, jwt);
    }

    @Test
    void registerCreatesInstitutionWithHashedPasswordAndLowerCaseEmail() {
        var result = service.registerInstitution(new RegisterRequest("KL University", "Admin@KLU.in", "secret123"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(users).save(saved.capture());
        assertThat(saved.getValue().getRole()).isEqualTo(Role.INSTITUTION);
        assertThat(saved.getValue().getEmail()).isEqualTo("admin@klu.in");
        assertThat(saved.getValue().getPasswordHash()).isNotEqualTo("secret123");
        assertThat(encoder.matches("secret123", saved.getValue().getPasswordHash())).isTrue();
        assertThat(result.role()).isEqualTo("INSTITUTION");
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(users.existsByEmail("a@b.com")).thenReturn(true);
        assertThatThrownBy(() -> service.registerInstitution(new RegisterRequest("X", "a@b.com", "secret123")))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getStatus()).isEqualTo(HttpStatus.CONFLICT);
        verify(users, never()).save(any());
    }

    @Test
    void loginWithWrongPasswordIsUnauthorized() {
        User user = new User("KLU", "a@b.com", encoder.encode("secret123"), Role.INSTITUTION);
        when(users.findByEmail("a@b.com")).thenReturn(Optional.of(user));
        assertThatThrownBy(() -> service.login(new LoginRequest("a@b.com", "wrong999")))
                .extracting(e -> ((ApiException) e).getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void loginWithUnknownEmailGivesSameMessageAsWrongPassword() {
        when(users.findByEmail("x@b.com")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.login(new LoginRequest("x@b.com", "secret123")))
                .hasMessage("Invalid email or password.");
    }

    @Test
    void suspendedAccountCannotLogin() {
        User user = new User("KLU", "a@b.com", encoder.encode("secret123"), Role.INSTITUTION);
        user.setStatus(AccountStatus.SUSPENDED);
        when(users.findByEmail("a@b.com")).thenReturn(Optional.of(user));
        assertThatThrownBy(() -> service.login(new LoginRequest("a@b.com", "secret123")))
                .extracting(e -> ((ApiException) e).getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void loginReturnsJwtWithUserIdAndRole() {
        User user = new User("KLU", "a@b.com", encoder.encode("secret123"), Role.INSTITUTION);
        user.setId(9L);
        when(users.findByEmail("a@b.com")).thenReturn(Optional.of(user));

        var response = service.login(new LoginRequest("a@b.com", "secret123"));
        AuthUser parsed = jwt.parse(response.token());

        assertThat(parsed.id()).isEqualTo(9L);
        assertThat(parsed.role()).isEqualTo("INSTITUTION");
        assertThat(parsed.name()).isEqualTo("KLU");
        assertThat(response.expiresIn()).isEqualTo(3600);
    }

    @Test
    void adminCannotSuspendOwnAccount() {
        assertThatThrownBy(() -> service.updateStatus(1L, 1L, AccountStatus.SUSPENDED))
                .extracting(e -> ((ApiException) e).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }
}
