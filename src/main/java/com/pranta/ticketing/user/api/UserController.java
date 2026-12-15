package com.pranta.ticketing.user.api;

import com.pranta.ticketing.user.application.Impl.UserServiceImpl;
import com.pranta.ticketing.user.dto.UserResponseDto;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController {

  private final UserServiceImpl userService;

  public UserController(UserServiceImpl userService) {
    this.userService = userService;
  }

  @PreAuthorize("hasAuthority('ROLE_ADMIN')")
  @GetMapping
  public ResponseEntity<List<UserResponseDto>> getAllUsers() {

    return ResponseEntity.ok(userService.getAllUsers());
  }

  @PreAuthorize("hasAuthority('ROLE_ADMIN')")
  @GetMapping("/{id}")
  public ResponseEntity<UserResponseDto> getUserById(@PathVariable UUID id) {
    UserResponseDto user = userService.getUserById(id);

    return ResponseEntity.ok(user);
  }

  @GetMapping("/me")
  public ResponseEntity<UserResponseDto> getMyProfile(Authentication authentication) {

    UserResponseDto user = userService.getMyProfile(authentication);

    return ResponseEntity.ok(user);
  }
}
