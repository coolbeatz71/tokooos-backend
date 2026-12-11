package com.tokooos.shared.presentation.auth;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Decides what the chain itself refuses, which is almost nothing.
 *
 * <p>
 * Reaching the endpoint is not permission to do anything. A visitor with no
 * credential is a normal caller here, because much of what this product
 * serves is meant to be read by anyone, so refusing them at the door would
 * refuse the common case.
 *
 * <p>
 * What a caller may actually do is decided twice, neither time here: admin
 * and client use cases live in separate packages, and the field itself
 * declares the level it needs. A capability is therefore never one missing
 * annotation away from being public.
 */
@Configuration(proxyBeanMethods = false)
public class SecurityConfiguration {

    /**
     * Builds the chain every request passes through.
     *
     * <p>
     * No session, no form, no browser login dialog. The credential is a token
     * carried on the request, so there is nothing to keep between requests and
     * nothing for a cross site request to borrow.
     *
     * <p>
     * Cross site request forgery protection is off because the attack it
     * prevents needs ambient authority: a credential a browser attaches on
     * its own, which is a cookie or a session. Neither exists here, and the
     * day either is introduced this decision has to be made again.
     *
     * @param http the chain being built
     * @return the chain
     * @throws Exception when the chain cannot be built
     */
    @Bean
    @SuppressWarnings("java:S4502")
    SecurityFilterChain apiSecurity(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .logout(logout -> logout.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .anonymous(Customizer.withDefaults())
                .authorizeHttpRequests(requests -> requests.anyRequest().permitAll())
                .build();
    }
}
