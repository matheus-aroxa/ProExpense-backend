package com.mat.proexpense_backend.email;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** For local development: writes the message to the log instead of sending it. */
public class LogEmailSender implements EmailSender {

  private static final Logger logger = LoggerFactory.getLogger(LogEmailSender.class);

  @Override
  public void send(EmailMessage message) {
    logger.info("Email not sent (log provider)\nTo: {}\nSubject: {}\n{}", message.to(), message.subject(), message.textBody());
  }
}
