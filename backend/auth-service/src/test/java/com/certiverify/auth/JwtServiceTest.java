package com.certiverify.auth;

import com.certiverify.auth.entity.Role;
import com.certiverify.auth.entity.User;
import com.certiverify.auth.security.JwtService;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private final JwtService jwt = new JwtService("unit-test-secret-unit-test-secret-unit-test-secret-1234", 60);

    private User admin() {
        User u = new User("CertiVerify", "admin@x.com", "hash", Role.ADMIN);
        u.setId(1L);
        return u;
    }

    @Test
    void tokenRoundTrip() {
        var user = jwt.parse(jwt.generate(admin()));
        assertThat(user.id()).isEqualTo(1L);
        assertThat(user.isAdmin()).isTrue();
        assertThat(user.email()).isEqualTo("admin@x.com");
    }

    @Test
    void changedTokenIsRejected() {
        String token = jwt.generate(admin());
        String tampered = token.substring(0, token.length() - 3) + (token.endsWith("aaa") ? "bbb" : "aaa");
        assertThatThrownBy(() -> jwt.parse(tampered)).isInstanceOf(JwtException.class);
    }

    @Test
    void tokenFromOtherSecretIsRejected() {
        String token = new JwtService("another-secret-another-secret-another-secret-12345", 60).generate(admin());
        assertThatThrownBy(() -> jwt.parse(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void expiredTokenIsRejected() {
        String token = new JwtService("unit-test-secret-unit-test-secret-unit-test-secret-1234", -1).generate(admin());
        assertThatThrownBy(() -> jwt.parse(token)).isInstanceOf(JwtException.class);
    }
}
