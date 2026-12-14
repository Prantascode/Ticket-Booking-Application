package com.pranta.ticketing.user.application.Impl;

import com.pranta.ticketing.common.exception.exceptions.InvalidRequestException;
import com.pranta.ticketing.common.exception.exceptions.ResourceNotFoundException;
import com.pranta.ticketing.user.application.AuthService;
import com.pranta.ticketing.user.domain.Role;
import com.pranta.ticketing.user.domain.User;
import com.pranta.ticketing.user.dto.UserLoginRequest;
import com.pranta.ticketing.user.dto.UserLoginResponse;
import com.pranta.ticketing.user.dto.UserRegisterDto;
import com.pranta.ticketing.user.dto.UserResponseDto;
import com.pranta.ticketing.user.infrastructure.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthServiceImpl implements AuthService {

  private UserRepository userRepository;
  private PasswordEncoder passwordEncoder;

  public AuthServiceImpl(UserRepository userRepository, PasswordEncoder passwordEncoder) {
    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
  }

  @Override
  public UserResponseDto registerUser(UserRegisterDto registerDto) {
    User user = new User();

    user.setEmail(registerDto.getEmail().trim().toLowerCase());
    user.setFullName(registerDto.getFullName());
    user.setPasswordHash(passwordEncoder.encode(registerDto.getPassword()));
    user.setRole(Role.USER);

    User savedUser = userRepository.save(user);

    return toDto(savedUser);
  }

  @Override
  public UserLoginResponse loginUser(UserLoginRequest loginDto) {

    String email = loginDto.email.trim().toLowerCase();
    User user =
        userRepository
            .findByEmail(email)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with email " + email));

    if (!passwordEncoder.matches(loginDto.password, user.getPasswordHash())) {
      throw new InvalidRequestException("Password doesn't match");
    }

    if (!user.isEnabled()) {
      throw new InvalidRequestException("User account is disabled");
    }

    return mapToLoginResponse(user);
  }

  private UserLoginResponse mapToLoginResponse(User user) {
    UserLoginResponse response = new UserLoginResponse();
    response.setEmail(user.getEmail());
    response.setName(user.getFullName());

    return response;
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
