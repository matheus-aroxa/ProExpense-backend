package com.mat.proexpense_backend.dto.response;

public record RefreshTokenResponse(
  String token,
  String type
) {

  public static RefreshTokenResponse bearer(String token) {
    return new RefreshTokenResponse(token, "Bearer");
  }
}
