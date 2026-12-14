package com.pranta.ticketing.user;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.pranta.ticketing.user.application.Impl.AuthServiceImpl;
import com.pranta.ticketing.user.domain.User;
import com.pranta.ticketing.user.dto.UserLoginRequest;
import com.pranta.ticketing.user.dto.UserLoginResponse;
import com.pranta.ticketing.user.dto.UserRegisterDto;
import com.pranta.ticketing.user.dto.UserResponseDto;
import com.pranta.ticketing.user.infrastructure.UserRepository;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
public class AuthServiceTest {
  @Mock private UserRepository userRepository;

  @Mock private PasswordEncoder passwordEncoder;

  @InjectMocks private AuthServiceImpl authService;

  @Test
  void createUser_ShouldReturnCreatedUserResponse() {

    // Arrange
    UserRegisterDto request = new UserRegisterDto();
    request.setEmail("test@example.com");
    request.setFullName("Test User");
    request.setPassword("password");
    UUID userId = UUID.fromString("71ab3364-4caa-458e-9cf9-39e567a5e19a");

    when(passwordEncoder.encode("password")).thenReturn("hashedPassword");

    User savedUser = new User();
    savedUser.setId(userId);
    savedUser.setEmail(request.getEmail());
    savedUser.setPasswordHash("hashedPassword");
    savedUser.setFullName(request.getFullName());
    savedUser.setEnabled(true);
    savedUser.setCreatedAt(Instant.now());
    savedUser.setUpdatedAt(Instant.now());

    when(userRepository.save(any(User.class))).thenReturn(savedUser);

    // Act
    UserResponseDto response = authService.registerUser(request);

    // Assert: Response
    assertNotNull(response);
    assertEquals(userId, response.getId());
    assertEquals("test@example.com", response.getEmail());
    assertEquals("Test User", response.getFullName());
    assertEquals("USER", response.getRole().name());
    assertTrue(response.isEnabled());
    assertEquals(savedUser.getCreatedAt(), response.getCreatedAt());
    assertEquals(savedUser.getUpdatedAt(), response.getUpdatedAt());

    // Assert: Password hashing
    verify(passwordEncoder, times(1)).encode("password");

    // Assert: Saved entity
    ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);

    verify(userRepository, times(1)).save(userCaptor.capture());

    User capturedUser = userCaptor.getValue();

    assertEquals("hashedPassword", capturedUser.getPasswordHash());
    assertEquals("test@example.com", capturedUser.getEmail());

    // Ensure raw password is not stored
    assertNotEquals("password", capturedUser.getPasswordHash());
  }

  @Test
  void loginUser_ShouldReturnLoginResponseForValidCredentials() {
    UserLoginRequest request = new UserLoginRequest();
    request.email = "Test@Example.com";
    request.password = "password";

    User user = new User();
    user.setEmail("test@example.com");
    user.setFullName("Test User");
    user.setPasswordHash("hashedPassword");
    user.setEnabled(true);

    when(userRepository.findByEmail("test@example.com")).thenReturn(java.util.Optional.of(user));
    when(passwordEncoder.matches("password", "hashedPassword")).thenReturn(true);

    UserLoginResponse response = authService.loginUser(request);

    assertNotNull(response);
    assertEquals("test@example.com", response.getEmail());
    assertEquals("Test User", response.getName());
  }
}
