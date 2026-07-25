package com.employeemanagerment.demo.service;

import com.employeemanagerment.demo.data.LoginDto;
import com.employeemanagerment.demo.data.LoginResponseDto;
import com.employeemanagerment.demo.data.SignUpDto;
import com.employeemanagerment.demo.data.UserDto;
import com.employeemanagerment.demo.entity.Roles;
import com.employeemanagerment.demo.entity.UserEntity;
import com.employeemanagerment.demo.repo.UserRepo;
import lombok.RequiredArgsConstructor;
import org.apache.catalina.Role;
import org.apache.catalina.User;
import org.modelmapper.ModelMapper;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SignUpService {
    private final UserRepo userRepo;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserService  userService;
    private final ModelMapper modelMapper;
    private final SessionService sessionService;

    public Boolean isUserNameExist(String username){
        return userRepo.existsByUsername(username);
    }

    public UserDto signUp(SignUpDto signUpDto) {
        if (isUserNameExist(signUpDto.getName())) {
            throw new IllegalArgumentException("Username already exists: " + signUpDto.getName());
        }

        UserEntity user = new UserEntity();
        user.setUsername(signUpDto.getName());
        user.setEmail(signUpDto.getEmail());
        user.setPassword(passwordEncoder.encode(signUpDto.getPassword()));
        user.setRole(String.valueOf(Roles.USER));

        UserEntity savedUser = userRepo.save(user);

        UserDto response = new UserDto();
        response.setId(savedUser.getId());
        response.setName(savedUser.getUsername());
        response.setEmail(savedUser.getEmail());
        response.setRole(savedUser.getRole());
        return response;
    }

    public LoginResponseDto login(LoginDto loginDto) {
        // authenticate will go into AuthenticationProvider and load the user by username and check the password and return the authentication object if successful
        Authentication authentication=authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(loginDto.getUsername(), loginDto.getPassword()));
        UserEntity userEntity = (UserEntity) authentication.getPrincipal();

        String accessToken = jwtService.generateAccessToken(userEntity);
        String refreshToken = jwtService.generateRefreshToken(userEntity);
        // Persist this refresh token as a session row so it can later be looked
        // up/revoked/evicted - the JWT by itself carries no server-side record.
        sessionService.generateNewSession(userEntity,refreshToken);

        return new LoginResponseDto(userEntity.getId(),accessToken, refreshToken);

    }

    public LoginResponseDto refreshToken(String refreshToken) {
        Long userId=jwtService.getUserIdFromToken(refreshToken);
        // Confirms this refresh token still has a live session row (not logged
        // out / not evicted for being over SESSION_LIMIT) before minting a new
        // access token - this is the actual revocation check, JWT verification
        // above only proves the token wasn't tampered with and hasn't expired.
        sessionService.validateSession(refreshToken);
        UserEntity user= userService.findById(userId);
        String accessToken= jwtService.generateAccessToken(user);

        return new LoginResponseDto(user.getId(), accessToken, refreshToken);
    }
}
