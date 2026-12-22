package com.mat.proexpense_backend.dto.request;

import com.mat.proexpense_backend.validation.StrongPassword;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SignUpRequest(
  @NotBlank(message = "Name is required")
  @Size(max = 255, message = "Name must be at most 255 characters")
  String name,

  @NotBlank(message = "Email is required")
  @Email(message = "Email is invalid")
  @Size(max = 255, message = "Email must be at most 255 characters")
  String email,

  @StrongPassword
  String password
) {}
