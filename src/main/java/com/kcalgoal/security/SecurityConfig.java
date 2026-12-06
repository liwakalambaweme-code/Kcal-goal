package com.kcalgoal.security;

import com.kcalgoal.session.SessionService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * The front desk. Every request passes: rate limit (auth addresses only) -> card reader -> rules -> controller.
 * Public: registration, login and recovery, the support info page. Everything else needs a valid session.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, SessionService sessions,
                                    @Value("${kcalgoal.rate-limit.auth-per-minute:60}") int authPerMinute)
            throws Exception {
        var limiter = new FixedWindowLimiter(authPerMinute, 60_000, System::currentTimeMillis);

        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(e -> e
                    .authenticationEntryPoint(new ApiAuthenticationEntryPoint())
                    .accessDeniedHandler(new ApiAccessDeniedHandler()))
            .addFilterBefore(new BearerTokenFilter(sessions), UsernamePasswordAuthenticationFilter.class)
            .addFilterBefore(new RateLimitFilter(limiter), BearerTokenFilter.class)
            .authorizeHttpRequests(rules -> rules
                    .requestMatchers("/error").permitAll()
                    // the support page is public to read; changing it is protected by its own admin key
                    .requestMatchers("/api/v1/support").permitAll()
                    // logout is deliberately always 204, even for an unknown token
                    .requestMatchers("/api/v1/auth/logout").permitAll()
                    .requestMatchers("/api/v1/auth/me", "/api/v1/auth/logout-all",
                            "/api/v1/auth/change-password").authenticated()
                    .requestMatchers("/api/v1/auth/**").permitAll()
                    .anyRequest().authenticated());
        return http.build();
    }

    /** We have no username/password users inside Spring: stops Spring inventing one with a random password. */
    @Bean
    UserDetailsService noBuiltInUsers() {
        return new InMemoryUserDetailsManager();
    }
}
