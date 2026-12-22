package com.mat.proexpense_backend.controller.docs;

import org.springframework.http.ResponseEntity;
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
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "Authentication", description = "User registration, sign in, token refresh and sign out")
@SecurityRequirements
public interface AuthControllerDocs {

  @Operation(
      summary = "Sign in",
      description = "Authenticates the user and returns a JWT that must be sent in the Authorization header as `Bearer <token>`, along with a refresh token used to obtain new access tokens")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Authenticated successfully"),
      @ApiResponse(responseCode = "400", description = "Invalid request body"),
      @ApiResponse(responseCode = "401", description = "Invalid email or password"),
      @ApiResponse(responseCode = "403", description = "Email not verified")
  })
  ResponseEntity<SignInResponse> signIn(SignInRequest request);

  @Operation(
      summary = "Sign up",
      description = "Registers an unverified user and emails a verification code. Signing up again with an unverified email replaces the pending registration")
  @ApiResponses({
      @ApiResponse(responseCode = "201", description = "User registered"),
      @ApiResponse(responseCode = "400", description = "Invalid request body"),
      @ApiResponse(responseCode = "409", description = "Email already in use")
  })
  ResponseEntity<UserResponse> signUp(SignUpRequest request);

  @Operation(
      summary = "Verify email",
      description = "Verifies the user with the emailed 6-digit code and signs them in")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Verified and signed in"),
      @ApiResponse(responseCode = "400", description = "Invalid request body, or invalid or expired code")
  })
  ResponseEntity<SignInResponse> verifyEmail(VerifyEmailRequest request);

  @Operation(
      summary = "Resend verification code",
      description = "Sends a new code to an unverified user, at most once a minute and 5 times in 24 hours. The response is the same whether or not a code was sent")
  @ApiResponses({
      @ApiResponse(responseCode = "204", description = "Request accepted"),
      @ApiResponse(responseCode = "400", description = "Invalid request body")
  })
  ResponseEntity<Void> resendVerification(ResendVerificationRequest request);

  @Operation(
      summary = "Forgot password",
      description = "Sends a 6-digit password reset code to a verified user, at most once a minute and 5 times in 24 hours. The response is the same whether or not a code was sent")
  @ApiResponses({
      @ApiResponse(responseCode = "204", description = "Request accepted"),
      @ApiResponse(responseCode = "400", description = "Invalid request body")
  })
  ResponseEntity<Void> forgotPassword(ForgotPasswordRequest request);

  @Operation(
      summary = "Check password reset code",
      description = "Tells whether the code is the current reset code, without using it up. Every check counts toward the 5 attempts a code allows")
  @ApiResponses({
      @ApiResponse(responseCode = "204", description = "The code is right"),
      @ApiResponse(responseCode = "400", description = "Invalid request body, or invalid or expired code")
  })
  ResponseEntity<Void> verifyResetCode(VerifyResetCodeRequest request);

  @Operation(
      summary = "Reset password",
      description = "Sets a new password using the emailed code, uses the code up and signs the user out everywhere. It does not sign the user in")
  @ApiResponses({
      @ApiResponse(responseCode = "204", description = "Password changed"),
      @ApiResponse(responseCode = "400", description = "Invalid request body, or invalid or expired code")
  })
  ResponseEntity<Void> resetPassword(ResetPasswordRequest request);

  @Operation(
      summary = "Refresh access token",
      description = "Exchanges a valid refresh token for a new JWT access token")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Access token refreshed"),
      @ApiResponse(responseCode = "400", description = "Refresh token missing"),
      @ApiResponse(responseCode = "401", description = "Refresh token invalid or expired")
  })
  ResponseEntity<RefreshTokenResponse> refresh(RefreshTokenRequest request);

  @Operation(
      summary = "Sign out",
      description = "Revokes the given refresh token. The current access token remains valid until it expires")
  @ApiResponses({
      @ApiResponse(responseCode = "204", description = "Signed out"),
      @ApiResponse(responseCode = "400", description = "Refresh token missing")
  })
  ResponseEntity<Void> signOut(RefreshTokenRequest request);
}
