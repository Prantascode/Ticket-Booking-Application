package com.pranta.ticketing.security.config;

import com.pranta.ticketing.common.exception.exceptions.ResourceNotFoundException;
import com.pranta.ticketing.user.domain.User;
import com.pranta.ticketing.user.infrastructure.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class CustomUserDetailsService implements UserDetailsService {

  private UserRepository userRepository;

  public CustomUserDetailsService(UserRepository userRepository) {
    this.userRepository = userRepository;
  }

  @Override
  public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {

    User user =
        userRepository
            .findByEmail(username)
            .orElseThrow(
                () -> new ResourceNotFoundException("User not found with email " + username));

    return new CustomUserDetails(user);
  }
}
