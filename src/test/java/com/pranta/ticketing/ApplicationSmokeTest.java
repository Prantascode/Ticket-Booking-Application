package com.pranta.ticketing;

import static org.assertj.core.api.Assertions.assertThat;

import com.pranta.ticketing.support.AbstractIntegrationTest;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

public class ApplicationSmokeTest extends AbstractIntegrationTest {

  @Autowired Flyway flyway;

  @Test
  void contextLoadsAndFlywayMigratesDatabase() {
    assertThat(flyway.info().applied()).isNotEmpty();
  }
}
