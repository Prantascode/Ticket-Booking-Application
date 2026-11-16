package com.pranta.ticketing.user.dto;

import lombok.Getter;
import lombok.Setter;

@Getter 
@Setter 
public class CreateUserRequest {
    
    public String email;
    public String fullName;
    public String password;
    public String role;
}
