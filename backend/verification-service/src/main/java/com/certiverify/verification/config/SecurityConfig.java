package com.certiverify.verification.config;

import com.certiverify.verification.exception.ErrorResponses;
import com.certiverify.verification.security.JwtAuthFilter;
import com.certiverify.verification.security.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.http.HttpMethod;

/**
 * Security for this service. The gateway already checks the JWT, but this service checks it
 * again so that calling the service directly on its own port does not skip security.
 * Role rules are on the controller methods (@PreAuthorize).
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtService jwtService, ObjectMapper mapper)
            throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> cors.disable())
                .httpBasic(basic -> basic.disable())
                .formLogin(form -> form.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health", "/actuator/info", "/error").permitAll()
                        .requestMatchers(HttpMethod.GET, "/verify/**").permitAll()
                        .requestMatchers("/internal/**").permitAll()

                        .anyRequest().authenticated())
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, e) -> ErrorResponses.write(response, mapper,
                                HttpStatus.UNAUTHORIZED, "Please log in. Your token is missing, invalid or expired.",
                                request.getRequestURI()))
                        .accessDeniedHandler((request, response, e) -> ErrorResponses.write(response, mapper,
                                HttpStatus.FORBIDDEN, "You do not have permission to do this.",
                                request.getRequestURI())))
                .addFilterBefore(new JwtAuthFilter(jwtService), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
