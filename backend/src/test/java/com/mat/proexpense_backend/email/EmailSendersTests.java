package com.mat.proexpense_backend.email;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

@ExtendWith(OutputCaptureExtension.class)
class EmailSendersTests {

  private static final EmailMessage MESSAGE = new EmailMessage("jane@example.com", "Your code", "Code 123456", "<p>123456</p>");

  private final ApplicationContextRunner context = new ApplicationContextRunner().withUserConfiguration(MailConfiguration.class);

  @Test
  void logSenderWritesTheMessage(CapturedOutput output) {
    new LogEmailSender().send(MESSAGE);

    assertThat(output).contains("jane@example.com", "Your code", "Code 123456");
  }

  @Test
  void brevoSenderPostsTheMessage() {
    RestClient.Builder builder = RestClient.builder();
    MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    server.expect(requestTo("https://api.brevo.com/v3/smtp/email"))
        .andExpect(method(HttpMethod.POST))
        .andExpect(header("api-key", "secret-key"))
        .andExpect(content().json("""
            {"sender":{"email":"no-reply@example.com","name":"ProExpense"},"to":[{"email":"jane@example.com"}],
             "subject":"Your code","textContent":"Code 123456","htmlContent":"<p>123456</p>"}"""))
        .andRespond(withStatus(HttpStatus.CREATED));

    new BrevoEmailSender(builder, brevo()).send(MESSAGE);

    server.verify();
  }

  @Test
  void brevoFailureLogsNoKeyOrCode(CapturedOutput output) {
    RestClient.Builder builder = RestClient.builder();
    MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    server.expect(requestTo("https://api.brevo.com/v3/smtp/email"))
        .andRespond(withStatus(HttpStatus.UNAUTHORIZED).body("secret-key 123456"));

    assertThatThrownBy(() -> new BrevoEmailSender(builder, brevo()).send(MESSAGE))
        .isInstanceOf(EmailDeliveryException.class);

    assertThat(output).contains("status 401").doesNotContain("secret-key", "123456");
  }

  @Test
  void logIsTheDefaultProvider() {
    this.context.run(c -> assertThat(c).getBean(EmailSender.class).isInstanceOf(LogEmailSender.class));
  }

  @Test
  void brevoCanBeSelected() {
    this.context.withPropertyValues("app.mail.provider=brevo", "app.mail.brevo.api-key=k", "app.mail.from-address=a@b.com")
        .run(c -> assertThat(c).getBean(EmailSender.class).isInstanceOf(BrevoEmailSender.class));
  }

  @Test
  void unknownProviderFailsStartup() {
    this.context.withPropertyValues("app.mail.provider=pigeon")
        .run(c -> assertThat(c.getStartupFailure()).hasStackTraceContaining("must be 'log' or 'brevo'"));
  }

  @Test
  void brevoWithoutKeyOrSenderFailsStartup() {
    this.context.withPropertyValues("app.mail.provider=brevo", "app.mail.from-address=a@b.com")
        .run(c -> assertThat(c.getStartupFailure()).hasStackTraceContaining("BREVO_API_KEY"));
    this.context.withPropertyValues("app.mail.provider=brevo", "app.mail.brevo.api-key=k")
        .run(c -> assertThat(c.getStartupFailure()).hasStackTraceContaining("MAIL_FROM_ADDRESS"));
  }

  private static MailProperties brevo() {
    return new MailProperties("brevo", "no-reply@example.com", "ProExpense", new MailProperties.Brevo("secret-key"));
  }
}
