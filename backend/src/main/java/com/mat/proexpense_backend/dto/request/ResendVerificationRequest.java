package com.mat.proexpense_backend.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record ResendVerificationRequest(
  @NotBlank(message = "Email is required")
  @Email(message = "Email is invalid")
  String email
) {}
