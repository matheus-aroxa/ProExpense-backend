package com.mat.proexpense_backend.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import com.mat.proexpense_backend.email.EmailMessage;

class PasswordResetEmailTests {

  private final Clock clock = Clock.fixed(Instant.parse("2031-05-01T00:00:00Z"), ZoneOffset.UTC);

  @Test
  void fillsTheTemplate() {
    EmailMessage message = new PasswordResetEmail(this.clock).to("o'neil&co@example.com", "482917");

    assertThat(message.subject()).isEqualTo("Your ProExpense password reset code");
    assertThat(message.htmlBody())
        .contains("<title>Your ProExpense password reset code</title>", "Reset your password", ">482917</span>", "&copy; 2031",
            "o&#39;neil&amp;co@example.com", "your password will stay the same")
        .doesNotContain("{{", "}}<");
    assertThat(message.textBody()).contains("482917", "o'neil&co@example.com", "If it wasn't you, ignore it");
  }

  @Test
  void verificationEmailKeepsItsWording() {
    EmailMessage message = new VerificationEmail(this.clock).to("a@example.com", "123456");

    assertThat(message.htmlBody()).contains("Verify your email", "You got this email because someone used", "ignore it and nothing will change")
        .doesNotContain("{{");
  }
}
