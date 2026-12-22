package com.mat.proexpense_backend.service;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import com.mat.proexpense_backend.configuration.JwtUtil;
import com.mat.proexpense_backend.dto.request.ForgotPasswordRequest;
import com.mat.proexpense_backend.dto.request.RefreshTokenRequest;
import com.mat.proexpense_backend.dto.request.ResetPasswordRequest;
import com.mat.proexpense_backend.dto.request.VerifyResetCodeRequest;
import com.mat.proexpense_backend.dto.request.ResendVerificationRequest;
import com.mat.proexpense_backend.dto.request.VerifyEmailRequest;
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
  private final EmailVerificationService verificationService;
  private final PasswordResetService passwordResetService;

  public AuthService(AuthenticationManager authenticationManager, RefreshTokenRepository refreshTokenRepository, UserRepository userRepository,
      PasswordEncoder encoder, JwtUtil jwtUtil, EmailVerificationService verificationService,
      PasswordResetService passwordResetService) {
    this.authenticationManager = authenticationManager;
    this.refreshTokenRepository = refreshTokenRepository;
    this.userRepository = userRepository;
    this.encoder = encoder;
    this.jwtUtil = jwtUtil;
    this.verificationService = verificationService;
    this.passwordResetService = passwordResetService;
  }

  public UserResponse signUp(SignUpRequest request) {
    String email = normalizeEmail(request.email());

    User user = this.userRepository.findUserByEmail(email).orElse(null);
    if (user != null && user.isEmailVerified()) {
      throw emailInUse();
    }

    String password = this.encoder.encode(request.password());
    if (user == null) {
      user = this.createUser(request.name(), email, password);
    } else {
      if (this.userRepository.replacePendingRegistration(user.getId(), request.name(), password) == 0) {
        throw emailInUse();
      }
      user.setName(request.name());
    }

    this.verificationService.sendCode(user);
    return UserResponse.from(user);
  }

  private User createUser(String name, String email, String password) {
    User user = new User();
    user.setName(name);
    user.setEmail(email);
    user.setPassword(password);

    try {
      return this.userRepository.saveAndFlush(user);
    } catch (DataIntegrityViolationException e) {
      throw emailInUse();
    }
  }

  private static ResponseStatusException emailInUse() {
    return new ResponseStatusException(HttpStatus.CONFLICT, EMAIL_ALREADY_IN_USE);
  }

  public SignInResponse verifyEmail(VerifyEmailRequest request) {
    return this.startSession(this.verificationService.verify(normalizeEmail(request.email()), request.code()));
  }

  public void resendVerification(ResendVerificationRequest request) {
    this.userRepository.findUserByEmail(normalizeEmail(request.email()))
        .filter(user -> !user.isEmailVerified())
        .ifPresent(this.verificationService::sendCode);
  }

  public void forgotPassword(ForgotPasswordRequest request) {
    this.userRepository.findUserByEmail(normalizeEmail(request.email()))
        .ifPresent(this.passwordResetService::sendCode);
  }

  public void verifyResetCode(VerifyResetCodeRequest request) {
    this.passwordResetService.check(normalizeEmail(request.email()), request.code());
  }

  public void resetPassword(ResetPasswordRequest request) {
    this.passwordResetService.reset(normalizeEmail(request.email()), request.code(), request.newPassword());
  }

  public SignInResponse signIn(SignInRequest request) {
    this.authenticationManager.authenticate(
        new UsernamePasswordAuthenticationToken(normalizeEmail(request.email()), request.password()));

    User user = this.userRepository.findUserByEmail(normalizeEmail(request.email())).get();

    // Checked only after the password, so it reveals nothing to someone who doesn't know it
    if (!user.isEmailVerified()) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Email not verified");
    }

    return this.startSession(user);
  }

  private SignInResponse startSession(User user) {
    return SignInResponse.bearer(this.jwtUtil.generateToken(user.getEmail()), this.createRefreshToken(user).getToken());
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
