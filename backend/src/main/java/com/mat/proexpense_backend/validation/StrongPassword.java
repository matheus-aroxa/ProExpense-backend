package com.mat.proexpense_backend.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.annotation.ElementType;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** The password rules shared by sign-up and password reset. Each rule reports its own message. */
@Documented
@Constraint(validatedBy = {})
@Target({ ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT })
@Retention(RetentionPolicy.RUNTIME)
@NotBlank(message = "Password is required")
@Size(min = 8, max = 72, message = "Password must be between 8 and 72 characters")
@Pattern(
  regexp = "^(?=.*[A-Za-z])(?=.*\\d)(?=.*[^A-Za-z\\d\\s]).*$",
  message = "Password must contain letters, numbers and special characters"
)
public @interface StrongPassword {

  String message() default "Password is invalid";

  Class<?>[] groups() default {};

  Class<? extends Payload>[] payload() default {};
}
