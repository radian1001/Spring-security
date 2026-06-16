package com.employeemanagerment.demo.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity httpSecurity) throws Exception {
        httpSecurity.authorizeHttpRequests(auth -> auth
                // Every endpoint currently requires a logged-in user.
                .anyRequest().authenticated()
        )
                // HTTP Basic is simple for REST clients such as Postman.
                .httpBasic(Customizer.withDefaults())
                // CSRF is enabled here because this app currently uses session-based login/form login.
                .csrf(Customizer.withDefaults())
                // If you switch to a stateless API, disable CSRF and set the session policy to STATELESS.
               // .sessionManagement(sessionConfig -> sessionConfig.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .formLogin(Customizer.withDefaults());
        return httpSecurity.build();

    }
}
