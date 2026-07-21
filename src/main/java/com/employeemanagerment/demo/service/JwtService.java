package com.employeemanagerment.demo.service;

import com.employeemanagerment.demo.entity.UserEntity;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Set;

@Service
public class JwtService {

    private static final String JWT_KEY = "demo-app-jwt-secret-key-must-be-32-bytes";

    private SecretKey secretKey() {
        return Keys.hmacShaKeyFor(JWT_KEY.getBytes(StandardCharsets.UTF_8));
    }

    // Generate a JWT token for the given user
    public String




    generateAccessToken(UserEntity user) {
        // Implement JWT token generation logic here
       return Jwts.builder()
                .subject(user.getId().toString())
                .claim("email", user.getEmail())
                .claim("roles", Set.of(user.getRole()))
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 1000 * 60 * 10)) // Token valid for 10 minutes
                .signWith(secretKey())
                .compact(); // Use a secure key in production
    }

    //generate the refresh token
    public String generateRefreshToken(UserEntity user){
        return Jwts.builder()
                .subject(user.getId().toString())
                .claim("email", user.getEmail())
                .claim("roles", Set.of(user.getRole()))
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 1000 * 60 * 10)) // Token valid for 10 minutes
                .signWith(secretKey())
                .compact();
    }

    //how to get user id from token
    //this method may throw exception if token is invalid or expired, you can handle it in your controller or service layer

    public Long getUserIdFromToken(String token){
        Claims claims= Jwts.parser()
                .verifyWith(secretKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
        return Long.valueOf(claims.getSubject()); // subject is the user id we set when generating the token
    }

}
