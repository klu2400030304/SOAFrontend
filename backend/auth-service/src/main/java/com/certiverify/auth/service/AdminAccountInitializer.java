package com.certiverify.auth.service;

import com.certiverify.auth.entity.Role;
import com.certiverify.auth.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Creates the first ADMIN account on start-up if it does not exist yet.
 * The login comes from application.properties (app.admin.*). Development values only.
 */
@Component
public class AdminAccountInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminAccountInitializer.class);

    private final UserRepository users;
    private final AuthService authService;
    private final String email;
    private final String password;
    private final String name;

    public AdminAccountInitializer(UserRepository users, AuthService authService,
                                   @Value("${app.admin.email}") String email,
                                   @Value("${app.admin.password}") String password,
                                   @Value("${app.admin.name:CertiVerify Administrator}") String name) {
        this.users = users;
        this.authService = authService;
        this.email = email;
        this.password = password;
        this.name = name;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!users.existsByEmail(email.trim().toLowerCase(Locale.ROOT))) {
            authService.createUser(name, email, password, Role.ADMIN);
            log.info("Created first ADMIN account: {}", email);
        }
    }
}
