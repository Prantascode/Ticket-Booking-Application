package com.pranta.ticketing.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.pranta.ticketing.user.domain.Role;
import com.pranta.ticketing.user.domain.User;
import com.pranta.ticketing.user.infrastructure.AdminBootstrap;
import com.pranta.ticketing.user.infrastructure.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AdminBootstrapTest {

  @Mock private UserRepository userRepository;
  @Mock private PasswordEncoder passwordEncoder;

  @Test
  void createsAdminUserWhenNotPresent() {
    when(userRepository.findByEmail("admin@ticketing.com")).thenReturn(Optional.empty());
    when(passwordEncoder.encode("admin123")).thenReturn("encoded-password");

    AdminBootstrap bootstrap =
        new AdminBootstrap(
            userRepository, passwordEncoder, " Admin@Ticketing.com ", "admin123", "System Admin");

    bootstrap.run(new DefaultApplicationArguments());

    ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
    verify(userRepository).save(userCaptor.capture());

    User saved = userCaptor.getValue();
    assertThat(saved.getEmail()).isEqualTo("admin@ticketing.com");
    assertThat(saved.getPasswordHash()).isEqualTo("encoded-password");
    assertThat(saved.getFullName()).isEqualTo("System Admin");
    assertThat(saved.getRole()).isEqualTo(Role.ADMIN);
    assertThat(saved.isEnabled()).isTrue();
  }

  @Test
  void skipsCreationWhenAdminAlreadyExists() {
    when(userRepository.findByEmail("admin@ticketing.com")).thenReturn(Optional.of(new User()));

    AdminBootstrap bootstrap =
        new AdminBootstrap(
            userRepository, passwordEncoder, "admin@ticketing.com", "admin123", "System Admin");

    bootstrap.run(new DefaultApplicationArguments());

    verify(userRepository, never()).save(any());
    verify(passwordEncoder, never()).encode(any());
  }

  @Test
  void skipsCreationWhenCredentialsAreBlank() {
    AdminBootstrap bootstrap =
        new AdminBootstrap(userRepository, passwordEncoder, "   ", "", "System Admin");

    bootstrap.run(new DefaultApplicationArguments());

    verify(userRepository, never()).findByEmail(any());
    verify(userRepository, never()).save(any());
  }
}
