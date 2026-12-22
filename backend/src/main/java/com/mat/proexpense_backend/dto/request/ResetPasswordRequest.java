package com.mat.proexpense_backend.dto.request;

import com.mat.proexpense_backend.validation.StrongPassword;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record ResetPasswordRequest(
  @NotBlank(message = "Email is required")
  @Email(message = "Email is invalid")
  String email,

  @NotBlank(message = "Code is required")
  @Pattern(regexp = "^[0-9]{6}$", message = "Code must be 6 digits")
  String code,

  @StrongPassword
  String newPassword
) {}
