package com.pranta.ticketing.user.application;

import com.pranta.ticketing.user.dto.UserLoginDto;
import com.pranta.ticketing.user.dto.UserLoginResponse;
import com.pranta.ticketing.user.dto.UserRegisterDto;
import com.pranta.ticketing.user.dto.UserResponseDto;

public interface AuthService {
  UserResponseDto registerUser(UserRegisterDto registerDto);

  UserLoginResponse loginUser(UserLoginDto loginDto);
}
