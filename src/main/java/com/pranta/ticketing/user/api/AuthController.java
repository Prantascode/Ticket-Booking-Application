package com.pranta.ticketing.user.api;

import com.pranta.ticketing.user.application.AuthService;
import com.pranta.ticketing.user.dto.UserLoginRequest;
import com.pranta.ticketing.user.dto.UserLoginResponse;
import com.pranta.ticketing.user.dto.UserRegisterDto;
import com.pranta.ticketing.user.dto.UserResponseDto;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

  private AuthService authService;

  public AuthController(AuthService authService) {
    this.authService = authService;
  }

  @PostMapping("/register")
  public ResponseEntity<UserResponseDto> registerUser(@RequestBody UserRegisterDto registerDto) {

    UserResponseDto responseDto = authService.registerUser(registerDto);

    return ResponseEntity.status(HttpStatus.CREATED).body(responseDto);
  }

  @PostMapping("/login")
  public ResponseEntity<UserLoginResponse> loginUser(@RequestBody UserLoginRequest loginDto) {
    UserLoginResponse responseDto = authService.loginUser(loginDto);
    return ResponseEntity.ok(responseDto);
  }
}
