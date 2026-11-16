package com.pranta.ticketing.user.dto;

import lombok.Getter;
import lombok.Setter;

@Getter 
@Setter 
public class UserResponse {
    public String id;
    public String email;
    public String fullName;
    public String role;
    public boolean enabled;
    public String createdAt;
    public String updatedAt;
}
