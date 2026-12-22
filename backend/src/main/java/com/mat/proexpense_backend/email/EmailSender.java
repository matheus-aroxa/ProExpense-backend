package com.mat.proexpense_backend.email;

/** The only thing the rest of the application knows about email providers. */
public interface EmailSender {

  /** @throws EmailDeliveryException when the provider does not accept the message */
  void send(EmailMessage message);
}
