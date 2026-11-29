package com.certiverify.certificate.crypto;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.PrivateKey;

/**
 * Loads the Ed25519 signing key from certificate.keys.directory, or creates it on the first start.
 * The private key is only used inside this class and is never returned by any API.
 */
@Component
public class SigningKeyManager {

    private static final Logger log = LoggerFactory.getLogger(SigningKeyManager.class);

    private final PrivateKey privateKey;
    private final String publicKeyBase64;
    private final String keyId;

    public SigningKeyManager(@Value("${certificate.keys.directory}") String directory)
            throws IOException, GeneralSecurityException {
        Path dir = Path.of(directory);
        Path privateFile = dir.resolve("ed25519-private.key");
        Path publicFile = dir.resolve("ed25519-public.key");

        if (Files.exists(privateFile) && Files.exists(publicFile)) {
            privateKey = Ed25519Keys.decodePrivate(Files.readString(privateFile, StandardCharsets.UTF_8).trim());
            publicKeyBase64 = Files.readString(publicFile, StandardCharsets.UTF_8).trim();
            Ed25519Keys.decodePublic(publicKeyBase64); // check it is a valid key
            log.info("Loaded Ed25519 signing key from {}", dir.toAbsolutePath());
        } else {
            Files.createDirectories(dir);
            KeyPair pair = Ed25519Keys.generate();
            privateKey = pair.getPrivate();
            publicKeyBase64 = Ed25519Keys.encodePublic(pair.getPublic());
            Files.writeString(privateFile, Ed25519Keys.encodePrivate(privateKey), StandardCharsets.UTF_8);
            Files.writeString(publicFile, publicKeyBase64, StandardCharsets.UTF_8);
            log.info("Created a new Ed25519 signing key in {}", dir.toAbsolutePath());
        }
        keyId = Ed25519Keys.keyId(publicKeyBase64);
    }

    public String sign(String canonicalText) {
        try {
            return Ed25519Keys.sign(privateKey, canonicalText);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Could not sign certificate", e);
        }
    }

    public String getKeyId() {
        return keyId;
    }

    public String getPublicKeyBase64() {
        return publicKeyBase64;
    }
}
