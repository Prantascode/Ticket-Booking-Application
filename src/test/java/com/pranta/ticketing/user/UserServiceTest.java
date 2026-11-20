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

import com.pranta.ticketing.user.application.UserService;
import com.pranta.ticketing.user.domain.Role;
import com.pranta.ticketing.user.domain.User;
import com.pranta.ticketing.user.dto.CreateUserRequest;
import com.pranta.ticketing.user.dto.UserResponse;
import com.pranta.ticketing.user.infrastructure.UserRepository;


@ExtendWith(MockitoExtension.class)
public class UserServiceTest {
    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;


     @Test
    void createUser_ShouldReturnCreatedUserResponse() {

        // Arrange
        CreateUserRequest request = new CreateUserRequest();
        request.setEmail("test@example.com");
        request.setFullName("Test User");
        request.setPassword("password");
        request.setRole(Role.USER);

        UUID userId = UUID.fromString(
                "71ab3364-4caa-458e-9cf9-39e567a5e19a"
        );

        when(passwordEncoder.encode("password"))
                .thenReturn("hashedPassword");

        User savedUser = new User();
        savedUser.setId(userId);
        savedUser.setEmail(request.getEmail());
        savedUser.setPasswordHash("hashedPassword");
        savedUser.setFullName(request.getFullName());
        savedUser.setRole(request.getRole());
        savedUser.setEnabled(true);
        savedUser.setCreatedAt(Instant.now());
        savedUser.setUpdatedAt(Instant.now());

        when(userRepository.save(any(User.class)))
                .thenReturn(savedUser);

        // Act
        UserResponse response = userService.createUser(request);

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
        ArgumentCaptor<User> userCaptor =
                ArgumentCaptor.forClass(User.class);

        verify(userRepository, times(1))
                .save(userCaptor.capture());

        User capturedUser = userCaptor.getValue();

        assertEquals("hashedPassword", capturedUser.getPasswordHash());
        assertEquals("test@example.com", capturedUser.getEmail());

        // Ensure raw password is not stored
        assertNotEquals("password", capturedUser.getPasswordHash());
    }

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

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        // Act
        UserResponse response = userService.getUserById(userId);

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

        when(userRepository.findById(userId))
                .thenReturn(Optional.empty());

        // Act & Assert
        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> userService.getUserById(userId)
        );

        assertEquals("User not found with id: " + userId, exception.getMessage());
        verify(userRepository, times(1)).findById(userId);
    }
}
