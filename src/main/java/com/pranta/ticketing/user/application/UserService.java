package com.pranta.ticketing.user.application;

import com.pranta.ticketing.user.dto.UserResponseDto;
import java.util.UUID;
import org.springframework.security.core.Authentication;

public interface UserService {

  UserResponseDto getUserById(UUID id);

  UserResponseDto getMyProfile(Authentication authentication);
}
