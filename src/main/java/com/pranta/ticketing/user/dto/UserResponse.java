package com.pranta.ticketing.user.dto;

import java.time.Instant;
import java.util.UUID;

import com.pranta.ticketing.user.domain.Role;

import lombok.Getter;
import lombok.Setter;

@Getter 
@Setter 
public class UserResponse {
    private UUID id;
    private String email;
    private String fullName;
    private Role role;
    private boolean enabled;
    private Instant createdAt;
    private Instant updatedAt;
}
