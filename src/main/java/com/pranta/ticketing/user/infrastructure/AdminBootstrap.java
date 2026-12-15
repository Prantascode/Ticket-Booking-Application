package com.pranta.ticketing.user.infrastructure;

import com.pranta.ticketing.user.domain.Role;
import com.pranta.ticketing.user.domain.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Bootstraps the initial admin user into the users table from environment configuration. */
@Component
public class AdminBootstrap implements ApplicationRunner {

  private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);
  private static final String DEFAULT_FULL_NAME = "System Admin";

  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;
  private final String adminEmail;
  private final String adminPassword;
  private final String adminFullName;

  public AdminBootstrap(
      UserRepository userRepository,
      PasswordEncoder passwordEncoder,
      @Value("${admin.email:}") String adminEmail,
      @Value("${admin.password:}") String adminPassword,
      @Value("${admin.full-name:" + DEFAULT_FULL_NAME + "}") String adminFullName) {
    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
    this.adminEmail = adminEmail;
    this.adminPassword = adminPassword;
    this.adminFullName = adminFullName;
  }

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    if (adminEmail == null
        || adminEmail.isBlank()
        || adminPassword == null
        || adminPassword.isBlank()) {
      log.warn("Admin bootstrap skipped: admin.email or admin.password is not configured");
      return;
    }

    String normalizedEmail = adminEmail.trim().toLowerCase();
    if (userRepository.findByEmail(normalizedEmail).isPresent()) {
      log.info("Admin bootstrap skipped: user already exists for email {}", normalizedEmail);
      return;
    }

    User admin = new User();
    admin.setEmail(normalizedEmail);
    admin.setPasswordHash(passwordEncoder.encode(adminPassword));
    admin.setFullName(
        (adminFullName == null || adminFullName.isBlank())
            ? DEFAULT_FULL_NAME
            : adminFullName.trim());
    admin.setRole(Role.ADMIN);
    admin.setEnabled(true);

    userRepository.save(admin);
    log.info("Admin user bootstrapped with email {}", normalizedEmail);
  }
}
