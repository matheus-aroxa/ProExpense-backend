package com.mat.proexpense_backend.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.mat.proexpense_backend.controller.docs.AuthControllerDocs;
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
import com.mat.proexpense_backend.service.AuthService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController implements AuthControllerDocs {

  private static final Logger logger = LoggerFactory.getLogger(AuthController.class);

  private final AuthService service;

  public AuthController(AuthService service) {
    this.service = service;
  }

  @Override
  @PostMapping("/signin")
  public ResponseEntity<SignInResponse> signIn(@Valid @RequestBody SignInRequest request) {
    logger.info("Trying to sign in");
    return ResponseEntity.ok(this.service.signIn(request));
  }

  @Override
  @PostMapping("/signup")
  public ResponseEntity<UserResponse> signUp(@Valid @RequestBody SignUpRequest request) {
    logger.info("Trying to sign up");
    return ResponseEntity.status(HttpStatus.CREATED).body(this.service.signUp(request));
  }

  @Override
  @PostMapping("/verify-email")
  public ResponseEntity<SignInResponse> verifyEmail(@Valid @RequestBody VerifyEmailRequest request) {
    logger.info("Verifying an email");
    return ResponseEntity.ok(this.service.verifyEmail(request));
  }

  @Override
  @PostMapping("/resend-verification")
  public ResponseEntity<Void> resendVerification(@Valid @RequestBody ResendVerificationRequest request) {
    logger.info("Resending a verification code");
    this.service.resendVerification(request);
    return ResponseEntity.noContent().build();
  }

  @Override
  @PostMapping("/forgot-password")
  public ResponseEntity<Void> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
    logger.info("Sending a password reset code");
    this.service.forgotPassword(request);
    return ResponseEntity.noContent().build();
  }

  @Override
  @PostMapping("/verify-reset-code")
  public ResponseEntity<Void> verifyResetCode(@Valid @RequestBody VerifyResetCodeRequest request) {
    logger.info("Checking a password reset code");
    this.service.verifyResetCode(request);
    return ResponseEntity.noContent().build();
  }

  @Override
  @PostMapping("/reset-password")
  public ResponseEntity<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
    logger.info("Resetting a password");
    this.service.resetPassword(request);
    return ResponseEntity.noContent().build();
  }

  @Override
  @PostMapping("/refresh")
  public ResponseEntity<RefreshTokenResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
    logger.info("Refreshing access token");
    return ResponseEntity.ok(this.service.refresh(request));
  }

  @Override
  @PostMapping("/logout")
  public ResponseEntity<Void> signOut(@Valid @RequestBody RefreshTokenRequest request) {
    logger.info("Signing out");
    this.service.signOut(request);
    return ResponseEntity.noContent().build();
  }
}
