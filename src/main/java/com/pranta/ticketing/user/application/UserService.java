package com.pranta.ticketing.user.application;

import java.util.UUID;

import com.pranta.ticketing.user.dto.UserResponseDto;

public interface UserService {
    
    UserResponseDto getUserById(UUID id);
}
