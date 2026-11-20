package com.pranta.ticketing.user;

import com.pranta.ticketing.support.AbstractIntegrationTest;
// import com.pranta.ticketing.support.TestDataFactory;
import com.pranta.ticketing.user.domain.User;
import com.pranta.ticketing.user.domain.Role;
import com.pranta.ticketing.user.infrastructure.UserRepository;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class UserRepositoryTest extends AbstractIntegrationTest {

    @Autowired UserRepository userRepository;
    @Autowired EntityManager em;

    @Test
    @Transactional
    void savesAndLoadsUser() {
        // Arrange
        User u = new User();
        u.setEmail("a@b.com");
        u.setPasswordHash("hash");
        u.setFullName("Test User");
        u.setRole(Role.USER);
        u.setEnabled(true);
        u.setCreatedAt(java.time.Instant.now());
        u.setUpdatedAt(java.time.Instant.now());

        // Act
        UUID id = userRepository.saveAndFlush(u).getId();
        em.clear();   // important

        User loaded = userRepository.findById(id).orElseThrow();

        // Assert
        assertEquals(id, loaded.getId());
        assertEquals("a@b.com", loaded.getEmail());
        assertNotNull(loaded.getCreatedAt());
        assertNotNull(loaded.getUpdatedAt());
        assertEquals(Role.USER, loaded.getRole());
        assertTrue(loaded.isEnabled());

    }
}