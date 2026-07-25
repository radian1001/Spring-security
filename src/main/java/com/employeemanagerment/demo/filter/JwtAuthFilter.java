package com.employeemanagerment.demo.filter;

import com.employeemanagerment.demo.entity.UserEntity;
import com.employeemanagerment.demo.service.JwtService;
import com.employeemanagerment.demo.service.UserService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {
    final private JwtService jwtService;
   final  private UserService userService;
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        final String requestTokenHeader = request.getHeader("Authorization");
        if (requestTokenHeader == null || !requestTokenHeader.startsWith("Bearer")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = requestTokenHeader.split("Bearer ")[1];
        Long userId = jwtService.getUserIdFromToken(token);

        // we are using SecurityContextHolder because it will check if there is already an authentication object in the security context, and if there is, it will not set the authentication again. This is important because we don't want to override the authentication if it is already set, as it may have been set by another filter or by the user logging in through a different method. By checking if the authentication is null before setting it, we ensure that we only set the authentication if it has not already been set, which helps to maintain the integrity of the security context and prevent any unintended consequences.
        if(userId!=null && SecurityContextHolder.getContext().getAuthentication() == null) {
            UserEntity user= userService.findById(userId);

            // Build the Authentication object Spring Security uses for this request.
            // Constructor args: (principal, credentials, authorities).
            //  - principal   = the UserEntity itself, so downstream code (controllers,
            //                  @PreAuthorize, etc.) can pull the full user off the context.
            //  - credentials = null, because the password was already verified at login
            //                  time when the JWT was issued; we only trust the token here.
            //  - authorities = user.getAuthorities(), i.e. the user's ROLE_* GrantedAuthority
            //                  list. This is what authorizeHttpRequests()/hasRole()/hasAuthority()
            //                  actually check. Passing authorities also flags this token as
            //                  "authenticated" (see the 3-arg vs 2-arg constructor), so
            //                  Spring Security treats the request as logged in without
            //                  re-running a login check.
            UsernamePasswordAuthenticationToken authenticationToken =
                    new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());

            //what this will do is it will set the details of the authentication token with the details of the request, such as the remote address and session id. This is important for security reasons, as it allows Spring Security to track the authentication and associate it with the correct user and session.
            authenticationToken.setDetails(
                    new WebAuthenticationDetailsSource().buildDetails(request)
            );
            SecurityContextHolder.getContext().setAuthentication(authenticationToken);
        }
        filterChain.doFilter(request, response);

        //with the response

    }
}
