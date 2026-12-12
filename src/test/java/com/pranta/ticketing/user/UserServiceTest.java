package com.pranta.ticketing.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.pranta.ticketing.user.application.Impl.UserServiceImpl;
import com.pranta.ticketing.user.domain.Role;
import com.pranta.ticketing.user.domain.User;
import com.pranta.ticketing.user.dto.UserRegisterDto;
import com.pranta.ticketing.user.dto.UserResponseDto;
import com.pranta.ticketing.user.infrastructure.UserRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
public class UserServiceTest {
  @Mock private UserRepository userRepository;

  @Mock private PasswordEncoder passwordEncoder;

  @InjectMocks private UserServiceImpl userService;


  @Test
  void shouldReturnUserWhenUserExists() {
    // Arrange
    UUID userId = UUID.fromString("71ab3364-4caa-458e-9cf9-39e567a5e19a");
    User user = new User();
    user.setId(userId);
    user.setEmail("test@example.com");
    user.setFullName("Test User");
    user.setRole(Role.USER);
    user.setEnabled(true);
    user.setCreatedAt(Instant.now());
    user.setUpdatedAt(Instant.now());

    when(userRepository.findById(userId)).thenReturn(Optional.of(user));

    // Act
    UserResponseDto response = userService.getUserById(userId);

    // Assert
    assertNotNull(response);
    assertEquals(userId, response.getId());
    assertEquals("test@example.com", response.getEmail());
    assertEquals("Test User", response.getFullName());
    assertEquals("USER", response.getRole().name());
    assertTrue(response.isEnabled());
    assertEquals(user.getCreatedAt(), response.getCreatedAt());
    assertEquals(user.getUpdatedAt(), response.getUpdatedAt());

    verify(userRepository, times(1)).findById(userId);
  }

  @Test
  void shouldThrowExceptionWhenUserDoesNotExist() {
    // Arrange
    UUID userId = UUID.fromString("71ab3364-4caa-458e-9cf9-39e567a5e19b");

    when(userRepository.findById(userId)).thenReturn(Optional.empty());

    // Act & Assert
    RuntimeException exception =
        assertThrows(RuntimeException.class, () -> userService.getUserById(userId));

    assertEquals("User not found with id: " + userId, exception.getMessage());
    verify(userRepository, times(1)).findById(userId);
  }
}
