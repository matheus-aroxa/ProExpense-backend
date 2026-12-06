package com.mat.proexpense_backend.service;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import com.mat.proexpense_backend.configuration.JwtUtil;
import com.mat.proexpense_backend.dto.request.RefreshTokenRequest;
import com.mat.proexpense_backend.dto.request.SignInRequest;
import com.mat.proexpense_backend.dto.request.SignUpRequest;
import com.mat.proexpense_backend.dto.response.RefreshTokenResponse;
import com.mat.proexpense_backend.dto.response.SignInResponse;
import com.mat.proexpense_backend.dto.response.UserResponse;
import com.mat.proexpense_backend.entitties.RefreshToken;
import com.mat.proexpense_backend.entitties.User;
import com.mat.proexpense_backend.repository.RefreshTokenRepository;
import com.mat.proexpense_backend.repository.UserRepository;

@Service
public class AuthService {

  @Value("${jwt.refresh-token-duration-ms}")
  private Long refreshTokenDurationMs;

  private static final String EMAIL_ALREADY_IN_USE = "Email already registered";

  private final AuthenticationManager authenticationManager;
  private final RefreshTokenRepository refreshTokenRepository;
  private final UserRepository userRepository;
  private final PasswordEncoder encoder;
  private final JwtUtil jwtUtil;

  public AuthService(AuthenticationManager authenticationManager, RefreshTokenRepository refreshTokenRepository, UserRepository userRepository,
      PasswordEncoder encoder, JwtUtil jwtUtil) {
    this.authenticationManager = authenticationManager;
    this.refreshTokenRepository = refreshTokenRepository;
    this.userRepository = userRepository;
    this.encoder = encoder;
    this.jwtUtil = jwtUtil;
  }

  public UserResponse signUp(SignUpRequest request) {
    String email = normalizeEmail(request.email());

    if (this.userRepository.existsByEmail(email)) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, EMAIL_ALREADY_IN_USE);
    }

    User user = new User();
    user.setName(request.name());
    user.setEmail(email);
    user.setPassword(this.encoder.encode(request.password()));

    try {
      return UserResponse.from(this.userRepository.saveAndFlush(user));
    } catch (DataIntegrityViolationException e) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, EMAIL_ALREADY_IN_USE);
    }
  }

  public SignInResponse signIn(SignInRequest request) {
    Authentication authentication = this.authenticationManager.authenticate(
        new UsernamePasswordAuthenticationToken(normalizeEmail(request.email()), request.password()));

    User user = this.userRepository.findUserByEmail(normalizeEmail(request.email())).get();

    return SignInResponse.bearer(this.jwtUtil.generateToken(authentication.getName()), this.createRefreshToken(user).getToken());
  }

  private String normalizeEmail(String email) {
    return email.trim().toLowerCase(Locale.ROOT);
  }

  public RefreshToken createRefreshToken(User user) {
    RefreshToken refreshToken = new RefreshToken();
    refreshToken.setUser(user);
    refreshToken.setToken(UUID.randomUUID().toString());
    refreshToken.setExpiryDate(Instant.now().plusMillis(refreshTokenDurationMs));

    return refreshTokenRepository.save(refreshToken);
  }

  public boolean isTokenExpired(RefreshToken token) {
    return token.getExpiryDate().isBefore(Instant.now());
  }

  public void signOut(RefreshTokenRequest request) {
    this.refreshTokenRepository.findByToken(request.refreshToken())
        .ifPresent(this.refreshTokenRepository::delete);
  }

  public RefreshTokenResponse refresh(RefreshTokenRequest request) {
    RefreshToken refreshToken = this.refreshTokenRepository.findByToken(request.refreshToken())
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid refresh token"));

    if (this.isTokenExpired(refreshToken)) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token expired");

    String jwt = this.jwtUtil.generateToken(refreshToken.getUser().getEmail());

    return RefreshTokenResponse.bearer(jwt);
  }
}
