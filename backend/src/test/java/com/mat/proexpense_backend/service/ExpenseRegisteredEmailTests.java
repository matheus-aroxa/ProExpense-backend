package com.mat.proexpense_backend.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import com.mat.proexpense_backend.email.EmailMessage;
import com.mat.proexpense_backend.enums.PaymentMethod;

class ExpenseRegisteredEmailTests {

  private final Clock clock = Clock.fixed(Instant.parse("2031-05-01T00:00:00Z"), ZoneOffset.UTC);
  private final ExpenseRegisteredEmail email = new ExpenseRegisteredEmail(this.clock, "https://app.example.com/");

  private ExpenseRegistered expense(String name, String description, String amount, int installments) {
    return new ExpenseRegistered(UUID.randomUUID(), UUID.randomUUID(), name, description, new BigDecimal(amount),
        PaymentMethod.CREDIT, LocalDate.of(2031, 4, 30), installments);
  }

  @Test
  void rendersEveryPlaceholderAndNoLeftovers() {
    EmailMessage message = this.email.to("bob@example.com", "Matheus", "Nubank", this.expense("Groceries", "Weekly", "245.9", 0));

    assertThat(message.htmlBody()).doesNotContain("{{", "}}").contains("&copy; 2031");
  }

  @Test
  void describesASingleExpense() {
    EmailMessage message = this.email.to("bob@example.com", "Matheus", "Nubank", this.expense("Groceries", "Weekly groceries", "245.9", 0));

    assertThat(message.to()).isEqualTo("bob@example.com");
    assertThat(message.subject()).isEqualTo("Matheus added an expense");
    assertThat(message.htmlBody()).contains("<title>Matheus added an expense</title>", "Nubank", "Groceries", "Weekly groceries",
        "R$ 245.90", "Matheus", "View in ProExpense", "href=\"https://app.example.com/transactions\"").doesNotContain("installments");
    assertThat(message.textBody()).contains("Expense: Groceries", "Description: Weekly groceries", "Amount: R$ 245.90",
        "Registered by: Matheus", "https://app.example.com/transactions", "member of the Nubank account").doesNotContain("installments");
  }

  @Test
  void showsNoDescriptionWhenThereIsNone() {
    assertThat(this.email.to("b@example.com", "A", "N", this.expense("Salary", null, "10", 0)).htmlBody()).contains("No description");
    assertThat(this.email.to("b@example.com", "A", "N", this.expense("Salary", "  ", "10", 0)).textBody()).contains("Description: No description");
  }

  @Test
  void cutsALongDescription() {
    String longText = "word ".repeat(60);

    EmailMessage message = this.email.to("b@example.com", "A", "N", this.expense("Salary", longText, "10", 0));

    assertThat(message.textBody()).contains("word...").doesNotContain(longText.trim());
  }

  @Test
  void showsTheInstallmentsOfAnInstallmentPurchase() {
    EmailMessage message = this.email.to("bob@example.com", "Ana", "Home", this.expense("TV", null, "600", 6));

    assertThat(message.htmlBody()).contains("R$ 600.00", "in 6 installments");
    assertThat(message.textBody()).contains("Amount: R$ 600.00 in 6 installments");
  }

  @Test
  void escapesWhatUsersTypedAndNeverTreatsItAsAPlaceholder() {
    EmailMessage message = this.email.to("bob@example.com", "<i>Ana</i>", "{{year}} & co",
        this.expense("<b>x</b>{{amount}}", "<script>1</script>", "10", 0));

    assertThat(message.htmlBody()).contains("&lt;b&gt;x&lt;/b&gt;{{amount}}", "&lt;i&gt;Ana&lt;/i&gt;", "{{year}} &amp; co",
        "&lt;script&gt;1&lt;/script&gt;").doesNotContain("<b>x</b>", "<i>Ana</i>", "<script>");
  }

  @Test
  void keepsTheSubjectOnOneLine() {
    EmailMessage message = this.email.to("bob@example.com", "Ana\r\nBcc: x", "Home", this.expense("a", null, "1", 0));

    assertThat(message.subject()).doesNotContain("\n", "\r");
  }
}
