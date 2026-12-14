package com.pranta.ticketing.user.application;

import com.pranta.ticketing.security.refresh.dto.RefreshTokenRequest;
import com.pranta.ticketing.user.dto.UserLoginRequest;
import com.pranta.ticketing.user.dto.UserLoginResponse;
import com.pranta.ticketing.user.dto.UserRegisterDto;
import com.pranta.ticketing.user.dto.UserResponseDto;

public interface AuthService {
  UserResponseDto registerUser(UserRegisterDto registerDto);

  UserLoginResponse loginUser(UserLoginRequest loginDto);

  UserLoginResponse refreshToken(RefreshTokenRequest request);

  void logout(RefreshTokenRequest request);
}
