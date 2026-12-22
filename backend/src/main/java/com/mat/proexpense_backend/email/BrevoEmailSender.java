package com.mat.proexpense_backend.email;

import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/** Sends through Brevo's transactional email REST API. */
public class BrevoEmailSender implements EmailSender {

  private static final Logger logger = LoggerFactory.getLogger(BrevoEmailSender.class);

  private final RestClient client;
  private final Map<String, String> sender;

  public BrevoEmailSender(RestClient.Builder builder, MailProperties properties) {
    this.client = builder
        .baseUrl("https://api.brevo.com/v3")
        .defaultHeader("api-key", properties.brevo().apiKey())
        .build();
    this.sender = Map.of("email", properties.fromAddress(), "name", properties.fromName());
  }

  @Override
  public void send(EmailMessage message) {
    Map<String, Object> body = Map.of(
        "sender", this.sender,
        "to", List.of(Map.of("email", message.to())),
        "subject", message.subject(),
        "textContent", message.textBody(),
        "htmlContent", message.htmlBody());

    try {
      this.client.post()
          .uri("/smtp/email")
          .contentType(MediaType.APPLICATION_JSON)
          .body(body)
          .retrieve()
          .toBodilessEntity();
    } catch (RestClientException e) {
      // The exception is not logged or chained: its message can carry the response body
      String reason = e instanceof RestClientResponseException response
          ? "status " + response.getStatusCode().value()
          : e.getClass().getSimpleName();
      logger.error("Brevo did not accept the email: {}", reason);
      throw new EmailDeliveryException("Brevo did not accept the email: " + reason);
    }
  }
}
