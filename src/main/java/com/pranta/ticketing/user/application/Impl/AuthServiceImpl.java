package com.pranta.ticketing.user.application.Impl;

import com.pranta.ticketing.common.exception.exceptions.InvalidRequestException;
import com.pranta.ticketing.common.exception.exceptions.ResourceNotFoundException;
import com.pranta.ticketing.security.config.CustomUserDetails;
import com.pranta.ticketing.security.jwt.JwtService;
import com.pranta.ticketing.security.refresh.domain.RefreshToken;
import com.pranta.ticketing.security.refresh.dto.RefreshTokenRequest;
import com.pranta.ticketing.security.refresh.infastructure.RefreshTokenRepository;
import com.pranta.ticketing.user.application.AuthService;
import com.pranta.ticketing.user.domain.Role;
import com.pranta.ticketing.user.domain.User;
import com.pranta.ticketing.user.dto.UserLoginRequest;
import com.pranta.ticketing.user.dto.UserLoginResponse;
import com.pranta.ticketing.user.dto.UserRegisterDto;
import com.pranta.ticketing.user.dto.UserResponseDto;
import com.pranta.ticketing.user.infrastructure.UserRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthServiceImpl implements AuthService {

  private static final SecureRandom SECURE_RANDOM = new SecureRandom();

  private final UserRepository userRepository;
  private final RefreshTokenRepository refreshTokenRepository;
  private final PasswordEncoder passwordEncoder;
  private final JwtService jwtService;

  public AuthServiceImpl(
      UserRepository userRepository,
      RefreshTokenRepository refreshTokenRepository,
      PasswordEncoder passwordEncoder,
      JwtService jwtService) {
    this.userRepository = userRepository;
    this.refreshTokenRepository = refreshTokenRepository;
    this.passwordEncoder = passwordEncoder;
    this.jwtService = jwtService;
  }

  @Override
  @Transactional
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
  @Transactional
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

    String rawRefreshToken = issueRefreshToken(user, UUID.randomUUID()).rawToken();
    return buildLoginResponse(user, rawRefreshToken);
  }

  @Override
  @Transactional
  public UserLoginResponse refreshToken(RefreshTokenRequest request) {
    String tokenHash = hashToken(request.getRefreshToken());
    RefreshToken existing =
        refreshTokenRepository
            .findByTokenHash(tokenHash)
            .orElseThrow(() -> new InvalidRequestException("Invalid refresh token"));

    Instant now = Instant.now();
    if (existing.getRevokedAt() != null) {
      // Reuse of a rotated/revoked token compromises the whole token family.
      refreshTokenRepository.revokeFamily(existing.getFamilyId(), now);
      throw new InvalidRequestException("Refresh token has been revoked");
    }

    if (existing.getExpiresAt().isBefore(now)) {
      throw new InvalidRequestException("Refresh token has expired");
    }

    User user = existing.getUser();
    if (!user.isEnabled()) {
      throw new InvalidRequestException("User account is disabled");
    }

    IssuedRefreshToken rotated = issueRefreshToken(user, existing.getFamilyId());
    existing.setRevokedAt(now);
    existing.setReplacedBy(rotated.entity().getId());
    refreshTokenRepository.save(existing);

    return buildLoginResponse(user, rotated.rawToken());
  }

  @Override
  @Transactional
  public void logout(RefreshTokenRequest request) {
    String tokenHash = hashToken(request.getRefreshToken());
    refreshTokenRepository
        .findByTokenHash(tokenHash)
        .filter(token -> token.getRevokedAt() == null)
        .ifPresent(
            token -> refreshTokenRepository.revokeFamily(token.getFamilyId(), Instant.now()));
  }

  private IssuedRefreshToken issueRefreshToken(User user, UUID familyId) {
    String rawToken = generateOpaqueToken();
    RefreshToken refreshToken = new RefreshToken();
    refreshToken.setUser(user);
    refreshToken.setTokenHash(hashToken(rawToken));
    refreshToken.setFamilyId(familyId);
    refreshToken.setExpiresAt(Instant.now().plusMillis(jwtService.getRefreshTokenExpirationMs()));
    RefreshToken saved = refreshTokenRepository.save(refreshToken);
    return new IssuedRefreshToken(rawToken, saved);
  }

  private UserLoginResponse buildLoginResponse(User user, String rawRefreshToken) {
    String accessToken = jwtService.generateAccessToken(new CustomUserDetails(user));
    UserLoginResponse response = new UserLoginResponse();
    response.setEmail(user.getEmail());
    response.setName(user.getFullName());
    response.setAccessToken(accessToken);
    response.setRefreshToken(rawRefreshToken);
    response.setTokenType("Bearer");
    response.setExpiresIn(jwtService.getAccessTokenExpirationMs() / 1000);
    return response;
  }

  private String generateOpaqueToken() {
    byte[] bytes = new byte[32];
    SECURE_RANDOM.nextBytes(bytes);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }

  private String hashToken(String rawToken) {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      byte[] hash = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(hash);
    } catch (NoSuchAlgorithmException ex) {
      throw new IllegalStateException("SHA-256 algorithm unavailable", ex);
    }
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

  private record IssuedRefreshToken(String rawToken, RefreshToken entity) {}
}
