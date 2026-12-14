package com.pranta.ticketing.user;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.pranta.ticketing.security.config.SecurityConfig;
import com.pranta.ticketing.security.jwt.JwtService;
import com.pranta.ticketing.security.refresh.dto.RefreshTokenRequest;
import com.pranta.ticketing.user.api.AuthController;
import com.pranta.ticketing.user.application.AuthService;
import com.pranta.ticketing.user.dto.UserLoginRequest;
import com.pranta.ticketing.user.dto.UserLoginResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
class AuthControllerTest {

  @Autowired private MockMvc mockMvc;

  @MockitoBean private AuthService authService;
  @MockitoBean private JwtService jwtService;
  @MockitoBean private UserDetailsService userDetailsService;

  @Test
  void login_ShouldBePermittedWithoutAuthAndReturnTokens() throws Exception {
    UserLoginResponse response = new UserLoginResponse();
    response.setEmail("alice@example.com");
    response.setName("Alice");
    response.setAccessToken("jwt-token");
    response.setRefreshToken("refresh-token");
    response.setTokenType("Bearer");
    response.setExpiresIn(900L);

    when(authService.loginUser(any(UserLoginRequest.class))).thenReturn(response);

    mockMvc
        .perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"alice@example.com\",\"password\":\"secret\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.email").value("alice@example.com"))
        .andExpect(jsonPath("$.accessToken").value("jwt-token"))
        .andExpect(jsonPath("$.refreshToken").value("refresh-token"))
        .andExpect(jsonPath("$.tokenType").value("Bearer"))
        .andExpect(jsonPath("$.expiresIn").value(900));
  }

  @Test
  void refresh_ShouldReturnNewTokens() throws Exception {
    UserLoginResponse response = new UserLoginResponse();
    response.setEmail("alice@example.com");
    response.setName("Alice");
    response.setAccessToken("new-jwt-token");
    response.setRefreshToken("new-refresh-token");
    response.setTokenType("Bearer");
    response.setExpiresIn(900L);

    when(authService.refreshToken(any(RefreshTokenRequest.class))).thenReturn(response);

    mockMvc
        .perform(
            post("/api/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"old-refresh-token\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.accessToken").value("new-jwt-token"))
        .andExpect(jsonPath("$.refreshToken").value("new-refresh-token"));
  }

  @Test
  void logout_ShouldReturnNoContent() throws Exception {
    mockMvc
        .perform(
            post("/api/auth/logout")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"some-refresh-token\"}"))
        .andExpect(status().isNoContent());

    verify(authService).logout(any(RefreshTokenRequest.class));
  }
}
