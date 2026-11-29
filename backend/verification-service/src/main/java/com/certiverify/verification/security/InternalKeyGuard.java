package com.certiverify.verification.security;

import com.certiverify.verification.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Protects /internal/** endpoints. Only other CertiVerify services know the key.
 * (These paths also have no route in the API Gateway.)
 */
@Component
public class InternalKeyGuard {

    public static final String HEADER = "X-Internal-Key";

    private final byte[] expected;

    public InternalKeyGuard(@Value("${internal.service-key}") String key) {
        this.expected = key.getBytes(StandardCharsets.UTF_8);
    }

    public void check(String providedKey) {
        byte[] provided = providedKey == null ? new byte[0] : providedKey.getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(expected, provided)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Internal service authentication failed.");
        }
    }
}
