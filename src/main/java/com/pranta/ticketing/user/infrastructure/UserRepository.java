package com.pranta.ticketing.user.infrastructure;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.pranta.ticketing.user.domain.User;

public interface UserRepository extends JpaRepository<User, UUID> {
    
}
