package com.blossom.ecomm.identity.presentation.rest;

import com.blossom.ecomm.identity.application.dto.AuthResult;
import com.blossom.ecomm.identity.application.dto.UserView;
import com.blossom.ecomm.identity.application.port.in.AuthenticationUseCase;
import com.blossom.ecomm.identity.presentation.request.LoginRequest;
import com.blossom.ecomm.identity.presentation.request.RegisterRequest;
import com.blossom.ecomm.identity.presentation.response.AuthResponse;
import jakarta.validation.Valid;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

  static final String COOKIE = "refresh_token";

  private final AuthenticationUseCase authentication;
  private final boolean cookieSecure;
  private final String sameSite;

  public AuthController(
      AuthenticationUseCase authentication,
      @Value("${app.auth.cookie-secure}") boolean cookieSecure,
      @Value("${app.auth.cookie-same-site}") String sameSite) {
    this.authentication = authentication;
    this.cookieSecure = cookieSecure;
    this.sameSite = sameSite;
  }

  @PostMapping("/register")
  public ResponseEntity<UserView> register(@Valid @RequestBody RegisterRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(authentication.register(request.name(), request.email(), request.password()));
  }

  @PostMapping("/login")
  public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
    return session(authentication.login(request.email(), request.password()));
  }

  @PostMapping("/refresh")
  public ResponseEntity<AuthResponse> refresh(
      @CookieValue(name = COOKIE, required = false) String refreshToken) {
    return session(authentication.refresh(refreshToken));
  }

  @PostMapping("/logout")
  public ResponseEntity<Void> logout(
      @CookieValue(name = COOKIE, required = false) String refreshToken) {
    authentication.logout(refreshToken);
    return ResponseEntity.noContent()
        .header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO).toString())
        .build();
  }

  private ResponseEntity<AuthResponse> session(AuthResult result) {
    return ResponseEntity.ok()
        .header(
            HttpHeaders.SET_COOKIE,
            cookie(result.refreshToken(), result.refreshTokenTtl()).toString())
        .header(HttpHeaders.CACHE_CONTROL, "no-store")
        .body(
            new AuthResponse(
                result.accessToken(),
                "Bearer",
                result.accessTokenTtl().toSeconds(),
                result.user()));
  }

  private ResponseCookie cookie(String value, Duration maxAge) {
    return ResponseCookie.from(COOKIE, value)
        .httpOnly(true)
        .secure(cookieSecure)
        .sameSite(sameSite)
        .path("/api/auth")
        .maxAge(maxAge)
        .build();
  }
}
