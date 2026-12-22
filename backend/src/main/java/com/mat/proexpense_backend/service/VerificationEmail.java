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

/**
 * The wording and layout live here, not in a provider's templates, so they survive a provider change.
 * The user's name is left out on purpose: anyone can sign up with any address and choose the name.
 */
@Component
class VerificationEmail {

  private static final String SUBJECT = "Your ProExpense verification code";
  private static final String HEADING = "Verify your email";
  private static final String INTRO = "Use this code to confirm that this email is yours.";
  private static final String INSTRUCTION = "Type this code in ProExpense. Don’t share it with anyone, not even with someone who says they work for ProExpense.";
  private static final String REASON = "You got this email because someone used <span style=\"color: #B9BAB6;\">{{email}}</span> on ProExpense. If it wasn’t you, ignore it and nothing will change.";

  private final String template = load("email/code-email.html");
  private final Clock clock;

  VerificationEmail(Clock clock) {
    this.clock = clock;
  }

  EmailMessage to(String email, String code) {
    String text = """
        Your ProExpense code is:

        %s

        Type it in ProExpense to confirm that this email is yours. Don't share it with anyone, not even with someone who says they work for ProExpense.

        You got this email because someone used %s on ProExpense. If it wasn't you, ignore it and nothing will change.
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
        .replace("{{email}}", escape(email));

    return new EmailMessage(email, SUBJECT, text, html);
  }

  private static String escape(String value) {
    return HtmlUtils.htmlEscape(value, StandardCharsets.UTF_8.name());
  }

  private static String load(String path) {
    try (InputStream stream = new ClassPathResource(path).getInputStream()) {
      return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
