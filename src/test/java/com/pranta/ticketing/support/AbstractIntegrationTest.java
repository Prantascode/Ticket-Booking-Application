package com.pranta.ticketing.support;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;

@SpringBootTest 
public abstract class AbstractIntegrationTest {

    @ServiceConnection 
    static final PostgreSQLContainer<?> postgreSQLContainer = new PostgreSQLContainer<>("postgres:15.3");

    static {
        postgreSQLContainer.start();
    }
}
