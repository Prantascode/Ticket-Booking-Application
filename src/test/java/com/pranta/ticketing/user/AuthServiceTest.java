package com.pranta.ticketing.user;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.pranta.ticketing.common.exception.exceptions.InvalidRequestException;
import com.pranta.ticketing.security.config.CustomUserDetails;
import com.pranta.ticketing.security.jwt.JwtService;
import com.pranta.ticketing.security.refresh.domain.RefreshToken;
import com.pranta.ticketing.security.refresh.dto.RefreshTokenRequest;
import com.pranta.ticketing.security.refresh.infastructure.RefreshTokenRepository;
import com.pranta.ticketing.user.application.Impl.AuthServiceImpl;
import com.pranta.ticketing.user.domain.Role;
import com.pranta.ticketing.user.domain.User;
import com.pranta.ticketing.user.dto.UserLoginRequest;
import com.pranta.ticketing.user.dto.UserLoginResponse;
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
public class AuthServiceTest {
  @Mock private UserRepository userRepository;
  @Mock private RefreshTokenRepository refreshTokenRepository;
  @Mock private PasswordEncoder passwordEncoder;
  @Mock private JwtService jwtService;

  @InjectMocks private AuthServiceImpl authService;

  @Test
  void createUser_ShouldReturnCreatedUserResponse() {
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

    UserResponseDto response = authService.registerUser(request);

    assertNotNull(response);
    assertEquals(userId, response.getId());
    assertEquals("test@example.com", response.getEmail());
    assertEquals("Test User", response.getFullName());
    assertEquals("USER", response.getRole().name());
    assertTrue(response.isEnabled());
    assertEquals(savedUser.getCreatedAt(), response.getCreatedAt());
    assertEquals(savedUser.getUpdatedAt(), response.getUpdatedAt());

    verify(passwordEncoder, times(1)).encode("password");

    ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
    verify(userRepository, times(1)).save(userCaptor.capture());

    User capturedUser = userCaptor.getValue();
    assertEquals("hashedPassword", capturedUser.getPasswordHash());
    assertEquals("test@example.com", capturedUser.getEmail());
    assertNotEquals("password", capturedUser.getPasswordHash());
  }

  @Test
  void loginUser_ShouldReturnLoginResponseWithTokensForValidCredentials() {
    UserLoginRequest request = new UserLoginRequest();
    request.email = "Test@Example.com";
    request.password = "password";

    User user = new User();
    user.setId(UUID.randomUUID());
    user.setEmail("test@example.com");
    user.setFullName("Test User");
    user.setPasswordHash("hashedPassword");
    user.setRole(Role.USER);
    user.setEnabled(true);

    when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));
    when(passwordEncoder.matches("password", "hashedPassword")).thenReturn(true);
    when(jwtService.getRefreshTokenExpirationMs()).thenReturn(604_800_000L);
    when(jwtService.getAccessTokenExpirationMs()).thenReturn(900_000L);
    when(jwtService.generateAccessToken(any(CustomUserDetails.class)))
        .thenReturn("jwt-access-token");
    when(refreshTokenRepository.save(any(RefreshToken.class)))
        .thenAnswer(inv -> {
          RefreshToken rt = inv.getArgument(0);
          rt.setId(UUID.randomUUID());
          return rt;
        });

    UserLoginResponse response = authService.loginUser(request);

    assertNotNull(response);
    assertEquals("test@example.com", response.getEmail());
    assertEquals("Test User", response.getName());
    assertEquals("jwt-access-token", response.getAccessToken());
    assertNotNull(response.getRefreshToken());
    assertEquals("Bearer", response.getTokenType());
    assertEquals(900L, response.getExpiresIn());

    ArgumentCaptor<RefreshToken> rtCaptor = ArgumentCaptor.forClass(RefreshToken.class);
    verify(refreshTokenRepository).save(rtCaptor.capture());
    assertEquals(64, rtCaptor.getValue().getTokenHash().length());
    assertNotEquals(response.getRefreshToken(), rtCaptor.getValue().getTokenHash());
  }

  @Test
  void refreshToken_ShouldRotateTokenAndReturnNewTokens() {
    User user = new User();
    user.setId(UUID.randomUUID());
    user.setEmail("test@example.com");
    user.setFullName("Test User");
    user.setRole(Role.USER);
    user.setEnabled(true);

    UUID familyId = UUID.randomUUID();
    RefreshToken existing = new RefreshToken();
    existing.setId(UUID.randomUUID());
    existing.setUser(user);
    existing.setFamilyId(familyId);
    existing.setExpiresAt(Instant.now().plusSeconds(3600));

    when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(existing));
    when(jwtService.getRefreshTokenExpirationMs()).thenReturn(604_800_000L);
    when(jwtService.getAccessTokenExpirationMs()).thenReturn(900_000L);
    when(jwtService.generateAccessToken(any(CustomUserDetails.class)))
        .thenReturn("new-access-token");
    when(refreshTokenRepository.save(any(RefreshToken.class)))
        .thenAnswer(inv -> {
          RefreshToken rt = inv.getArgument(0);
          if (rt.getId() == null) {
            rt.setId(UUID.randomUUID());
          }
          return rt;
        });

    RefreshTokenRequest request = new RefreshTokenRequest();
    request.setRefreshToken("raw-refresh-token");

    UserLoginResponse response = authService.refreshToken(request);

    assertEquals("new-access-token", response.getAccessToken());
    assertNotNull(response.getRefreshToken());
    assertNotNull(existing.getRevokedAt());
    assertNotNull(existing.getReplacedBy());
    verify(refreshTokenRepository, times(2)).save(any(RefreshToken.class));
  }

  @Test
  void refreshToken_ShouldRevokeFamilyWhenRevokedTokenReused() {
    UUID familyId = UUID.randomUUID();
    RefreshToken revoked = new RefreshToken();
    revoked.setId(UUID.randomUUID());
    revoked.setFamilyId(familyId);
    revoked.setRevokedAt(Instant.now().minusSeconds(60));
    revoked.setExpiresAt(Instant.now().plusSeconds(3600));

    when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(revoked));

    RefreshTokenRequest request = new RefreshTokenRequest();
    request.setRefreshToken("reused-token");

    assertThrows(InvalidRequestException.class, () -> authService.refreshToken(request));
    verify(refreshTokenRepository).revokeFamily(eq(familyId), any(Instant.class));
  }

  @Test
  void logout_ShouldRevokeTokenFamily() {
    UUID familyId = UUID.randomUUID();
    RefreshToken token = new RefreshToken();
    token.setId(UUID.randomUUID());
    token.setFamilyId(familyId);
    token.setExpiresAt(Instant.now().plusSeconds(3600));

    when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(token));

    RefreshTokenRequest request = new RefreshTokenRequest();
    request.setRefreshToken("raw-refresh-token");

    authService.logout(request);

    verify(refreshTokenRepository).revokeFamily(eq(familyId), any(Instant.class));
  }
}
