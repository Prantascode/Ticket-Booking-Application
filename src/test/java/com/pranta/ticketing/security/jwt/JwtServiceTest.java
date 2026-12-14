package com.pranta.ticketing.security.jwt;

import static org.junit.jupiter.api.Assertions.*;

import com.pranta.ticketing.security.config.CustomUserDetails;
import com.pranta.ticketing.user.domain.Role;
import com.pranta.ticketing.user.domain.User;
import io.jsonwebtoken.ExpiredJwtException;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

  private static final String TEST_SECRET =
      "dGhpcy1pcy1hLXZlcnktbG9uZy1kZXYtc2VjcmV0LWtleS1mb3Itand0LXRva2Vucy1hdC1sZWFzdC0yNTYtYml0cw==";

  private JwtService jwtService;
  private CustomUserDetails userDetails;

  @BeforeEach
  void setUp() {
    jwtService = new JwtService(TEST_SECRET, 900_000L, 604_800_000L);

    User user = new User();
    user.setId(UUID.fromString("71ab3364-4caa-458e-9cf9-39e567a5e19a"));
    user.setEmail("alice@example.com");
    user.setPasswordHash("hashed");
    user.setFullName("Alice");
    user.setRole(Role.USER);
    user.setEnabled(true);
    userDetails = new CustomUserDetails(user);
  }

  @Test
  void generateAccessToken_ShouldContainUsernameAndClaims() {
    String token = jwtService.generateAccessToken(userDetails);

    assertNotNull(token);
    assertEquals("alice@example.com", jwtService.extractUsername(token));
    assertEquals(
        "71ab3364-4caa-458e-9cf9-39e567a5e19a",
        jwtService.extractClaim(token, claims -> claims.get("userId", String.class)));
    assertEquals(
        "USER", jwtService.extractClaim(token, claims -> claims.get("role", String.class)));
    assertTrue(jwtService.isTokenValid(token, userDetails));
  }

  @Test
  void isTokenValid_ShouldReturnFalseForDifferentUser() {
    String token = jwtService.generateAccessToken(userDetails);

    User other = new User();
    other.setEmail("bob@example.com");
    other.setRole(Role.USER);
    other.setEnabled(true);

    assertFalse(jwtService.isTokenValid(token, new CustomUserDetails(other)));
  }

  @Test
  void isTokenValid_ShouldReturnFalseWhenUserDisabled() {
    String token = jwtService.generateAccessToken(userDetails);

    User disabled = new User();
    disabled.setEmail("alice@example.com");
    disabled.setRole(Role.USER);
    disabled.setEnabled(false);

    assertFalse(jwtService.isTokenValid(token, new CustomUserDetails(disabled)));
  }

  @Test
  void extractUsername_ShouldThrowWhenTokenExpired() {
    JwtService expiredJwtService = new JwtService(TEST_SECRET, -1000L, 604_800_000L);
    String token = expiredJwtService.generateAccessToken(userDetails);

    assertThrows(ExpiredJwtException.class, () -> expiredJwtService.extractUsername(token));
  }
}
