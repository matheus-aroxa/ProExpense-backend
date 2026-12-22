package com.mat.proexpense_backend.email;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("app.mail")
public record MailProperties(
    @DefaultValue("log") String provider,
    @DefaultValue("") String fromAddress,
    @DefaultValue("ProExpense") String fromName,
    @DefaultValue Brevo brevo) {

  public record Brevo(@DefaultValue("") String apiKey) {

    @Override
    public String toString() {
      return "Brevo[apiKey=***]";
    }
  }

  /** Binding fails, and so does startup, when the selected provider can't work. */
  public MailProperties {
    if (!provider.equalsIgnoreCase("log") && !provider.equalsIgnoreCase("brevo")) {
      throw new IllegalArgumentException("app.mail.provider (EMAIL_PROVIDER) must be 'log' or 'brevo', not '" + provider + "'");
    }
    if (provider.equalsIgnoreCase("brevo")) {
      require(brevo.apiKey(), "app.mail.brevo.api-key (BREVO_API_KEY)");
      require(fromAddress, "app.mail.from-address (MAIL_FROM_ADDRESS)");
    }
  }

  private static void require(String value, String setting) {
    if (value.isBlank()) {
      throw new IllegalArgumentException(setting + " is required when the email provider is 'brevo'");
    }
  }
}
