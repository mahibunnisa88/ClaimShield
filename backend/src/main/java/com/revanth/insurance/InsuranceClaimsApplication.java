package com.revanth.insurance;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

// We authenticate with our own users table + JWT, so the default in-memory user is not needed.
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class InsuranceClaimsApplication {

    public static void main(String[] args) {
        SpringApplication.run(InsuranceClaimsApplication.class, args);
    }
}
