package com.mat.proexpense_backend.email;

public class EmailDeliveryException extends RuntimeException {

  public EmailDeliveryException(String message) {
    super(message);
  }
}
