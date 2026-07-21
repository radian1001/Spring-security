package com.employeemanagerment.demo.service;

import com.employeemanagerment.demo.data.LoginDto;
import com.employeemanagerment.demo.data.LoginResponseDto;
import com.employeemanagerment.demo.data.SignUpDto;
import com.employeemanagerment.demo.data.UserDto;
import com.employeemanagerment.demo.entity.UserEntity;
import com.employeemanagerment.demo.repo.UserRepo;
import lombok.RequiredArgsConstructor;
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
        user.setRole("USER");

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
        return new LoginResponseDto(userEntity.getId(),accessToken, refreshToken);

    }

    public LoginResponseDto refreshToken(String refreshToken) {
        Long userId=jwtService.getUserIdFromToken(refreshToken);
        UserEntity user= userService.findById(userId);
        String accessToken= jwtService.generateAccessToken(user);
        return new LoginResponseDto(user.getId(), accessToken, refreshToken);
    }
}
