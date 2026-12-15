package com.pranta.ticketing.user.application.Impl;

import com.pranta.ticketing.common.exception.exceptions.ResourceNotFoundException;
import com.pranta.ticketing.user.application.UserService;
import com.pranta.ticketing.user.domain.User;
import com.pranta.ticketing.user.dto.UserResponseDto;
import com.pranta.ticketing.user.infrastructure.UserRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
public class UserServiceImpl implements UserService {

  private final UserRepository userRepository;

  public UserServiceImpl(UserRepository userRepository) {

    this.userRepository = userRepository;
  }

  public List<UserResponseDto> getAllUsers() {

    return userRepository.findAll().stream().map(this::toDto).toList();
  }

  public UserResponseDto getUserById(UUID id) {

    User user =
        userRepository
            .findById(id)
            .orElseThrow(() -> new RuntimeException("User not found with id: " + id));

    return toDto(user);
  }

  @Override
  public UserResponseDto getMyProfile(Authentication authentication) {
    String email = authentication.getName();

    User userInfo =
        userRepository
            .findByEmail(email)
            .orElseThrow(() -> new ResourceNotFoundException("User not Found"));

    return toDto(userInfo);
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
