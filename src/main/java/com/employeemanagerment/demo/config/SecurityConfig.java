package com.employeemanagerment.demo.config;

import com.employeemanagerment.demo.filter.JwtAuthFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity httpSecurity) throws Exception {
        httpSecurity.authorizeHttpRequests(auth -> auth
                .requestMatchers("/post/**","/auth/**").permitAll()
                        .requestMatchers("/posts/**").hasRole("ADMIN")
                // Every endpoint currently requires a logged-in user.
                .anyRequest().authenticated()
        )
                // HTTP Basic is simple for REST clients such as Postman.
                .httpBasic(Customizer.withDefaults())
                // CSRF is enabled here because this app currently uses session-based login/form login.
                .csrf(csrfConfig ->csrfConfig.disable())
                // If you switch to a stateless API, disable CSRF and set the session policy to STATELESS.
                .sessionManagement(sessionConfig -> sessionConfig.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
                // Keep this app API-only: unauthenticated requests should return 401, not redirect to a login page.
                .formLogin(formLoginConfig -> formLoginConfig.disable());
        return httpSecurity.build();

    }


    //creating bean for authentication manager to be used in the auth service for authenticating the user credentials and generating the token
    @Bean
    AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
         AuthenticationManager authenticationManager = config.getAuthenticationManager();
        return authenticationManager;
    }
}
