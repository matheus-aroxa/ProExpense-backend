package com.mat.proexpense_backend.service;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.ZoneOffset;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;
import com.mat.proexpense_backend.email.EmailMessage;

/** The password reset code email. It shares its layout with the verification email. The user's name is left out on purpose. */
@Component
class PasswordResetEmail {

  private static final String SUBJECT = "Your ProExpense password reset code";
  private static final String HEADING = "Reset your password";
  private static final String INTRO = "Use this code to choose a new password for your account.";
  private static final String INSTRUCTION = "Type this code in ProExpense. Don’t share it with anyone, not even with someone who says they work for ProExpense.";
  private static final String REASON = "You got this email because someone asked to reset the password of <span style=\"color: #B9BAB6;\">{{email}}</span> on ProExpense. If it wasn’t you, ignore it and your password will stay the same.";

  private final String template = load("email/code-email.html");
  private final Clock clock;

  PasswordResetEmail(Clock clock) {
    this.clock = clock;
  }

  EmailMessage to(String email, String code) {
    String text = """
        Your ProExpense password reset code is:

        %s

        Type it in ProExpense to choose a new password. Don't share it with anyone, not even with someone who says they work for ProExpense.

        You got this email because someone asked to reset the password of %s on ProExpense. If it wasn't you, ignore it and your password will stay the same.
        """.formatted(code, email);

    // The address is filled in last, so nothing inside it is treated as a placeholder
    String html = this.template
        .replace("{{subject}}", SUBJECT)
        .replace("{{heading}}", HEADING)
        .replace("{{intro}}", INTRO)
        .replace("{{instruction}}", INSTRUCTION)
        .replace("{{reason}}", REASON)
        .replace("{{code}}", code)
        .replace("{{year}}", String.valueOf(this.clock.instant().atZone(ZoneOffset.UTC).getYear()))
        .replace("{{email}}", HtmlUtils.htmlEscape(email, StandardCharsets.UTF_8.name()));

    return new EmailMessage(email, SUBJECT, text, html);
  }

  private static String load(String path) {
    try (InputStream stream = new ClassPathResource(path).getInputStream()) {
      return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
