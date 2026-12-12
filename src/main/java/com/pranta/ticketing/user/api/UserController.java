package com.pranta.ticketing.user.api;

import com.pranta.ticketing.user.application.Impl.UserServiceImpl;
import com.pranta.ticketing.user.dto.UserRegisterDto;
import com.pranta.ticketing.user.dto.UserResponseDto;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController {

  private final UserServiceImpl userService;

  public UserController(UserServiceImpl userService) {
    this.userService = userService;
  }

  @GetMapping
  public ResponseEntity<List<UserResponseDto>> getAllUsers() {

    return ResponseEntity.ok(userService.getAllUsers());
  }

  @GetMapping("/{id}")
  public ResponseEntity<UserResponseDto> getUserById(@PathVariable UUID id) {
    UserResponseDto user = userService.getUserById(id);

    return ResponseEntity.ok(user);
  }
}
