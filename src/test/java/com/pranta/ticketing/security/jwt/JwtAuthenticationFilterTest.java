package com.pranta.ticketing.security.jwt;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.pranta.ticketing.security.config.CustomUserDetails;
import com.pranta.ticketing.user.domain.Role;
import com.pranta.ticketing.user.domain.User;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

  @Mock private JwtService jwtService;
  @Mock private UserDetailsService userDetailsService;
  @Mock private FilterChain filterChain;

  private JwtAuthenticationFilter filter;

  @BeforeEach
  void setUp() {
    filter = new JwtAuthenticationFilter(jwtService, userDetailsService);
    SecurityContextHolder.clearContext();
  }

  @AfterEach
  void tearDown() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void doFilterInternal_ShouldAuthenticateWhenBearerTokenValid() throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer valid.jwt.token");
    MockHttpServletResponse response = new MockHttpServletResponse();

    User user = new User();
    user.setEmail("alice@example.com");
    user.setRole(Role.USER);
    user.setEnabled(true);
    CustomUserDetails userDetails = new CustomUserDetails(user);

    when(jwtService.extractUsername("valid.jwt.token")).thenReturn("alice@example.com");
    when(userDetailsService.loadUserByUsername("alice@example.com")).thenReturn(userDetails);
    when(jwtService.isTokenValid("valid.jwt.token", userDetails)).thenReturn(true);

    filter.doFilterInternal(request, response, filterChain);

    assertNotNull(SecurityContextHolder.getContext().getAuthentication());
    assertEquals(
        "alice@example.com", SecurityContextHolder.getContext().getAuthentication().getName());
    verify(filterChain).doFilter(request, response);
  }

  @Test
  void doFilterInternal_ShouldSkipWhenAuthorizationHeaderMissing() throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest();
    MockHttpServletResponse response = new MockHttpServletResponse();

    filter.doFilterInternal(request, response, filterChain);

    assertNull(SecurityContextHolder.getContext().getAuthentication());
    verifyNoInteractions(jwtService, userDetailsService);
    verify(filterChain).doFilter(request, response);
  }

  @Test
  void doFilterInternal_ShouldClearContextWhenTokenInvalid() throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer bad.token");
    MockHttpServletResponse response = new MockHttpServletResponse();

    when(jwtService.extractUsername("bad.token")).thenThrow(new JwtException("Invalid signature"));

    filter.doFilterInternal(request, response, filterChain);

    assertNull(SecurityContextHolder.getContext().getAuthentication());
    verify(filterChain).doFilter(request, response);
  }
}
