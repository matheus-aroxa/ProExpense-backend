package com.mat.proexpense_backend.service;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;
import com.mat.proexpense_backend.email.EmailMessage;

/** Tells an account member that someone else registered an expense. It shares its look with the code emails. */
@Component
class ExpenseRegisteredEmail {

  private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{(\\w+)}}");
  private static final int DESCRIPTION_LIMIT = 120;
  private static final String NO_DESCRIPTION = "No description";
  private static final String CURRENCY = "R$";
  private static final String HIGHLIGHT = "<span style=\"color: #ECEAE4;\">%s</span>";

  private final String template = load("email/expense-registered.html");
  private final Clock clock;
  private final String link;

  ExpenseRegisteredEmail(Clock clock, @Value("${app.frontend-url:http://localhost:4200}") String frontendUrl) {
    this.clock = clock;
    this.link = frontendUrl.replaceAll("/+$", "") + "/transactions";
  }

  EmailMessage to(String recipientEmail, String registrantName, String accountName, ExpenseRegistered expense) {
    String registrant = oneLine(registrantName);
    String account = oneLine(accountName);
    String subject = "%s added an expense".formatted(registrant);
    String amount = "%s %s".formatted(CURRENCY, expense.totalAmount().setScale(2, RoundingMode.HALF_UP).toPlainString());
    String description = describe(expense.description());
    boolean installments = expense.installmentsNumber() > 1;
    String reason = "You got this email because you are a member of the %s account on ProExpense.";

    StringBuilder text = new StringBuilder()
        .append(subject).append(" in the ").append(account).append(" account.\n\n")
        .append("Expense: ").append(expense.expenseName()).append('\n')
        .append("Description: ").append(description).append('\n')
        .append("Amount: ").append(amount);
    if (installments) {
      text.append(" in ").append(expense.installmentsNumber()).append(" installments");
    }
    text.append('\n')
        .append("Registered by: ").append(registrant).append("\n\n")
        .append("View in ProExpense: ").append(this.link).append("\n\n")
        .append(reason.formatted(account)).append('\n');

    String installmentsHtml = installments
        ? "<div style=\"margin-top: 2px; font-size: 13px; line-height: 1.4; color: #8B8D93;\">in %d installments</div>"
            .formatted(expense.installmentsNumber())
        : "";

    // One pass over the template, so nothing a user typed is ever treated as a placeholder
    Map<String, String> values = Map.ofEntries(
        Map.entry("subject", escape(subject)),
        Map.entry("preview", escape("%s added %s in %s".formatted(registrant, amount, account))),
        Map.entry("heading", escape(subject)),
        Map.entry("intro", "In the " + HIGHLIGHT.formatted(escape(account)) + " account."),
        Map.entry("name", escape(expense.expenseName())),
        Map.entry("description", escape(description)),
        Map.entry("amount", escape(amount)),
        Map.entry("installments", installmentsHtml),
        Map.entry("registrant", escape(registrant)),
        Map.entry("url", escape(this.link)),
        Map.entry("reason", reason.formatted(HIGHLIGHT.formatted(escape(account)))),
        Map.entry("year", String.valueOf(this.clock.instant().atZone(ZoneOffset.UTC).getYear())));
    String html = PLACEHOLDER.matcher(this.template)
        .replaceAll(match -> Matcher.quoteReplacement(values.getOrDefault(match.group(1), match.group())));

    return new EmailMessage(recipientEmail, subject, text.toString(), html);
  }

  private static String describe(String description) {
    if (description == null || description.isBlank()) {
      return NO_DESCRIPTION;
    }
    String clean = oneLine(description);
    return clean.length() > DESCRIPTION_LIMIT ? clean.substring(0, DESCRIPTION_LIMIT).stripTrailing() + "..." : clean;
  }

  /** Subjects must stay on one line. */
  private static String oneLine(String value) {
    return value.replaceAll("\\s+", " ").trim();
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
