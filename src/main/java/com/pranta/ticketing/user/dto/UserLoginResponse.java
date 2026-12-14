package com.pranta.ticketing.user.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserLoginResponse {
  private String email;
  private String name;
  private String accessToken;
  private String refreshToken;
  private String tokenType = "Bearer";
  private long expiresIn;
}
