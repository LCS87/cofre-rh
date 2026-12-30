package com.cofrerh.api.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class SecurityBeansConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        // Argon2id com parâmetros padrão do Spring Security (v5.8).
        return Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8();
    }
}
