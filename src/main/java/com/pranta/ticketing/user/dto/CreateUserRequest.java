package com.pranta.ticketing.user.dto;

import com.pranta.ticketing.user.domain.Role;

import lombok.Getter;
import lombok.Setter;

@Getter 
@Setter 
public class CreateUserRequest {
    
    public String email;
    public String fullName;
    public String password;
    public Role role;
}
