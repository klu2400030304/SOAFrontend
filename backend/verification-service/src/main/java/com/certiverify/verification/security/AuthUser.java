package com.certiverify.verification.security;

/** The logged-in user, read from the JWT. Used as the Spring Security principal. */
public record AuthUser(Long id, String email, String name, String role) {

    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }
}
