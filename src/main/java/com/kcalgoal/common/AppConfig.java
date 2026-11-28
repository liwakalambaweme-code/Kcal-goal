package com.kcalgoal.common;

import com.kcalgoal.auth.LoginProperties;
import com.kcalgoal.auth.TermsProperties;
import com.kcalgoal.session.SessionProperties;
import com.kcalgoal.verification.VerificationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
@EnableConfigurationProperties({
        VerificationProperties.class, TermsProperties.class,
        LoginProperties.class, SessionProperties.class})
public class AppConfig {

    /** BCrypt from spring-security-crypto only; the full Spring Security starter is not used yet. */
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}