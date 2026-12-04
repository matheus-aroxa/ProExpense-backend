package com.mat.proexpense_backend.dto.response;

public record SignInResponse(
  String token,
  String type,
  String refreshToken
) {

  public static SignInResponse bearer(String token, String refreshToken) {
    return new SignInResponse(token, "Bearer", refreshToken);
  }
}
