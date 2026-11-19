package com.pranta.ticketing.Controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.pranta.ticketing.user.application.UserService;
import com.pranta.ticketing.user.domain.Role;
import com.pranta.ticketing.user.domain.User;
import com.pranta.ticketing.user.dto.UserResponse;

@WebMvcTest 
public class UserControllerTest {
    
    @Autowired 
    private MockMvc mockMvc;

    @MockitoBean 
    private UserService userService;

    @Test 
    @WithMockUser(
        username = "admin",
        password = "admin123",
        roles = "ADMIN")
    void ShouldReturnUserExists() throws Exception {
        // Test implementation goes here
        UUID userId = UUID.fromString(
                "71ab3364-4caa-458e-9cf9-39e567a5e19a"
        );
        //Arrange
        User user = new User();
        user.setId(userId);
        user.setEmail("test@example.com");
        user.setFullName("Test User");
        user.setRole(Role.USER);
        user.setEnabled(true);
        user.setCreatedAt(Instant.now());
        user.setUpdatedAt(Instant.now());

        UserResponse userResponse = new UserResponse();
        userResponse.setId(user.getId());
        userResponse.setEmail(user.getEmail());
        userResponse.setFullName(user.getFullName());
        userResponse.setRole(user.getRole());
        userResponse.setEnabled(user.isEnabled());
        userResponse.setCreatedAt(user.getCreatedAt());
        userResponse.setUpdatedAt(user.getUpdatedAt());

        when(userService.getUserById(userId)).thenReturn(userResponse);

        // Act & Assert
        mockMvc.perform(get("/api/users/{id}", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(userResponse.getId().toString()))
                .andExpect(jsonPath("$.email").value(userResponse.getEmail()))
                .andExpect(jsonPath("$.fullName").value(userResponse.getFullName()))
                .andExpect(jsonPath("$.role").value(userResponse.getRole().name()))
                .andExpect(jsonPath("$.enabled").value(userResponse.isEnabled()))
                .andExpect(jsonPath("$.createdAt").value(userResponse.getCreatedAt().toString()))
                .andExpect(jsonPath("$.updatedAt").value(userResponse.getUpdatedAt().toString()));
                
        verify(userService).getUserById(userId);

    }
}
