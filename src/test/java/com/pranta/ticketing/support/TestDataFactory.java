package com.pranta.ticketing.support;

import com.pranta.ticketing.user.domain.Role;
import com.pranta.ticketing.user.domain.User;

public final class TestDataFactory {

    private TestDataFactory() {}

    public static User user(String email) {
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash("hashedPassword");
        user.setFullName("Test User");
        user.setRole(Role.USER);
        return user;
    }
}