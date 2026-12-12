package com.pranta.ticketing.user.application.Impl;

import java.time.Instant;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.pranta.ticketing.user.application.AuthService;
import com.pranta.ticketing.user.domain.Role;
import com.pranta.ticketing.user.domain.User;
import com.pranta.ticketing.user.dto.UserLoginDto;
import com.pranta.ticketing.user.dto.UserRegisterDto;
import com.pranta.ticketing.user.dto.UserResponseDto;
import com.pranta.ticketing.user.infrastructure.UserRepository;

@Service
public class AuthServiceImpl implements AuthService {
    
    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    

    public AuthServiceImpl(UserRepository userRepository, PasswordEncoder passwordEncoder){
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }


    @Override
    public UserResponseDto registerUser(UserRegisterDto registerDto) {
        User user = new User();

        user.setEmail(registerDto.getEmail());
        user.setFullName(registerDto.getFullName());
        user.setPasswordHash(passwordEncoder.encode(registerDto.getPassword()));
        user.setRole(Role.USER);

        User savedUser = userRepository.save(user);

        return toDto(savedUser);
    }


    @Override
    public UserResponseDto loginUser(UserLoginDto loginDto) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'loginUser'");
    }

    private UserResponseDto toDto(User user) {

    UserResponseDto response = new UserResponseDto();

    response.setId(user.getId());
    response.setEmail(user.getEmail());
    response.setFullName(user.getFullName());
    response.setRole(user.getRole());
    response.setEnabled(user.isEnabled());
    response.setCreatedAt(user.getCreatedAt());
    response.setUpdatedAt(user.getUpdatedAt());

    return response;
  } 

}
