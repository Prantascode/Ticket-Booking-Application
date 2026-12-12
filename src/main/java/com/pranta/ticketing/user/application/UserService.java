package com.pranta.ticketing.user.application;

import com.pranta.ticketing.user.dto.UserResponseDto;
import java.util.UUID;

public interface UserService {

  UserResponseDto getUserById(UUID id);
}
