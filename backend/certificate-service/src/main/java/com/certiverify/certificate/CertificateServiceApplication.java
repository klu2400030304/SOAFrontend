package com.certiverify.certificate;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/** Issues, signs (Ed25519) and revokes certificates, and makes QR codes. Port 8083. */
@SpringBootApplication
@EnableFeignClients
public class CertificateServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CertificateServiceApplication.class, args);
    }
}
