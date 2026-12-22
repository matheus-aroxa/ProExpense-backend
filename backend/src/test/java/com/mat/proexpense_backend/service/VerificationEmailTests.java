package com.mat.proexpense_backend.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import com.mat.proexpense_backend.email.EmailMessage;

class VerificationEmailTests {

  private final Clock clock = Clock.fixed(Instant.parse("2031-05-01T00:00:00Z"), ZoneOffset.UTC);

  @Test
  void fillsTheTemplate() throws Exception {
    EmailMessage message = new VerificationEmail(this.clock).to("o'neil&co@example.com", "482917");

    assertThat(message.subject()).isEqualTo("Your ProExpense verification code");
    assertThat(message.htmlBody())
        .contains("<title>Your ProExpense verification code</title>", "Verify your email", ">482917</span>", "&copy; 2031",
            "proexpense-logo.png", "o&#39;neil&amp;co@example.com")
        .doesNotContain("{{", "}}<", "15 minutes", "border: 1px");
    assertThat(message.textBody()).contains("482917", "o'neil&co@example.com");

    Files.writeString(Path.of("target/verification-email.html"), message.htmlBody());
  }

}
