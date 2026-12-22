package com.mat.proexpense_backend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import com.mat.proexpense_backend.email.EmailDeliveryException;
import com.mat.proexpense_backend.email.EmailMessage;
import com.mat.proexpense_backend.email.EmailSender;

/** Runs against the configured database. Every test is rolled back. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PasswordResetFlowTests {

  private static final String PASSWORD = "secret-123";
  private static final String NEW_PASSWORD = "brand-new-456!";
  private static final String INVALID_CODE = "Invalid or expired reset code";

  @Autowired
  private MockMvc mvc;

  @MockitoBean
  private EmailSender emailSender;

  @MockitoBean
  private Clock clock;

  private final List<EmailMessage> sent = new ArrayList<>();
  private final String email = "reset-" + UUID.randomUUID() + "@example.com";
  private Instant now = Instant.parse("2030-01-01T00:00:00Z");

  @BeforeEach
  void setUp() throws Exception {
    org.mockito.Mockito.when(this.clock.instant()).thenAnswer(call -> this.now);
    doAnswer(call -> this.sent.add(call.getArgument(0))).when(this.emailSender).send(any());
  }

  /** Signs up and verifies the user, then forgets the verification email. */
  private void verifiedUser() throws Exception {
    send("signup", "{\"name\":\"Jane\",\"email\":\"%s\",\"password\":\"%s\"}".formatted(this.email, PASSWORD));
    send("verify-email", "{\"email\":\"%s\",\"code\":\"%s\"}".formatted(this.email, lastCode())).andExpect(status().isOk());
    this.sent.clear();
    this.now = this.now.plusSeconds(120);
  }

  @Test
  void aVerifiedUserResetsThePasswordWithTheCode() throws Exception {
    verifiedUser();
    String refreshToken = signIn(PASSWORD).andExpect(status().isOk()).andReturn().getResponse().getContentAsString()
        .replaceAll(".*\"refreshToken\":\"([^\"]+)\".*", "$1");

    forgot(this.email.toUpperCase()).andExpect(status().isNoContent());
    assertThat(this.sent).singleElement().satisfies(message -> {
      assertThat(message.to()).isEqualTo(this.email);
      assertThat(message.subject()).isEqualTo("Your ProExpense password reset code");
    });
    String code = lastCode();

    reset(code, NEW_PASSWORD).andExpect(status().isNoContent()).andExpect(jsonPath("$.token").doesNotExist());

    signIn(NEW_PASSWORD).andExpect(status().isOk());
    signIn(PASSWORD).andExpect(status().isUnauthorized());
    send("refresh", "{\"refreshToken\":\"%s\"}".formatted(refreshToken)).andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.detail").value("Invalid refresh token"));
    reset(code, "another-789!").andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").value(INVALID_CODE));
  }

  @Test
  void unknownAndUnverifiedEmailsGetNothingButLookTheSame() throws Exception {
    forgot("nobody@example.com").andExpect(status().isNoContent());

    send("signup", "{\"name\":\"Jane\",\"email\":\"%s\",\"password\":\"%s\"}".formatted(this.email, PASSWORD));
    this.sent.clear();
    forgot(this.email).andExpect(status().isNoContent());
    assertThat(this.sent).isEmpty();

    check("000000").andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").value(INVALID_CODE));
    reset("000000", NEW_PASSWORD).andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").value(INVALID_CODE));
    send("reset-password", "{\"email\":\"nobody@example.com\",\"code\":\"000000\",\"newPassword\":\"%s\"}".formatted(NEW_PASSWORD))
        .andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").value(INVALID_CODE));
  }

  @Test
  void checkingTheCodeDoesNotUseItUp() throws Exception {
    verifiedUser();
    forgot(this.email);
    String code = lastCode();

    check(code).andExpect(status().isNoContent());
    check(code).andExpect(status().isNoContent());
    reset(code, NEW_PASSWORD).andExpect(status().isNoContent());
    check(code).andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").value(INVALID_CODE));
  }

  @Test
  void aCodeCanResetToTheSamePassword() throws Exception {
    verifiedUser();
    forgot(this.email);

    reset(lastCode(), PASSWORD).andExpect(status().isNoContent());
    signIn(PASSWORD).andExpect(status().isOk());
  }

  @Test
  void onlyTheLatestCodeWorksAndItExpires() throws Exception {
    verifiedUser();
    forgot(this.email);
    String first = lastCode();

    this.now = this.now.plusSeconds(60);
    forgot(this.email);
    assertThat(this.sent).hasSize(2);
    if (!first.equals(lastCode())) {
      check(first).andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").value(INVALID_CODE));
    }

    this.now = this.now.plus(Duration.ofMinutes(15));
    check(lastCode()).andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").value(INVALID_CODE));
    reset(lastCode(), NEW_PASSWORD).andExpect(status().isBadRequest());
    signIn(PASSWORD).andExpect(status().isOk());
  }

  @Test
  void checksAndResetsShareTheFiveAttempts() throws Exception {
    verifiedUser();
    forgot(this.email);
    String wrong = lastCode().equals("000000") ? "111111" : "000000";

    for (int attempt = 0; attempt < 3; attempt++) {
      check(wrong).andExpect(status().isBadRequest());
    }
    for (int attempt = 0; attempt < 2; attempt++) {
      reset(wrong, NEW_PASSWORD).andExpect(status().isBadRequest());
    }
    check(lastCode()).andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").value(INVALID_CODE));
    reset(lastCode(), NEW_PASSWORD).andExpect(status().isBadRequest());
    signIn(PASSWORD).andExpect(status().isOk());

    this.now = this.now.plusSeconds(61);
    forgot(this.email);
    check(lastCode()).andExpect(status().isNoContent());
  }

  @Test
  void theFifthAttemptCanStillSucceed() throws Exception {
    verifiedUser();
    forgot(this.email);
    String wrong = lastCode().equals("000000") ? "111111" : "000000";

    for (int attempt = 0; attempt < 4; attempt++) {
      check(wrong).andExpect(status().isBadRequest());
    }
    check(lastCode()).andExpect(status().isNoContent());
  }

  @Test
  void sendsAreLimitedPerMinuteAndPerDay() throws Exception {
    verifiedUser();
    forgot(this.email).andExpect(status().isNoContent());
    this.now = this.now.plusSeconds(59);
    forgot(this.email).andExpect(status().isNoContent());
    assertThat(this.sent).hasSize(1);

    for (int i = 0; i < 6; i++) {
      this.now = this.now.plusSeconds(61);
      forgot(this.email).andExpect(status().isNoContent());
    }
    assertThat(this.sent).hasSize(5);

    this.now = this.now.plus(Duration.ofHours(24));
    forgot(this.email);
    assertThat(this.sent).hasSize(6);
  }

  @Test
  void aFailedSendDoesNotCountAndKeepsTheEarlierCode() throws Exception {
    verifiedUser();
    doThrow(new EmailDeliveryException("down")).when(this.emailSender).send(any());
    forgot(this.email).andExpect(status().isNoContent());

    // Allowed immediately
    doAnswer(call -> this.sent.add(call.getArgument(0))).when(this.emailSender).send(any());
    forgot(this.email);
    assertThat(this.sent).hasSize(1);
    String delivered = lastCode();

    this.now = this.now.plusSeconds(61);
    doThrow(new EmailDeliveryException("down")).when(this.emailSender).send(any());
    forgot(this.email).andExpect(status().isNoContent());
    check(delivered).andExpect(status().isNoContent());
  }

  @Test
  void resetCodesAndVerificationCodesAreIndependent() throws Exception {
    send("signup", "{\"name\":\"Jane\",\"email\":\"%s\",\"password\":\"%s\"}".formatted(this.email, PASSWORD));
    String verification = lastCode();
    send("verify-email", "{\"email\":\"%s\",\"code\":\"%s\"}".formatted(this.email, verification)).andExpect(status().isOk());

    // Not limited by the verification code sent a moment ago
    forgot(this.email);
    assertThat(this.sent).hasSize(2);
    check(lastCode()).andExpect(status().isNoContent());
  }

  @Test
  void invalidInputIsReportedByFieldAndKeepsTheCode() throws Exception {
    send("forgot-password", "{}").andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.email").exists());
    send("forgot-password", "{\"email\":\"not-an-email\"}").andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.email").exists());
    send("verify-reset-code", "{\"code\":\"12ab\"}").andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors.email").exists()).andExpect(jsonPath("$.errors.code").exists());
    send("reset-password", "{\"code\":\"12ab\",\"newPassword\":\"weak\"}").andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors.email").exists()).andExpect(jsonPath("$.errors.code").exists())
        .andExpect(jsonPath("$.errors.newPassword").exists());
    verify(this.emailSender, never()).send(any());

    verifiedUser();
    forgot(this.email);
    String code = lastCode();
    for (int attempt = 0; attempt < 6; attempt++) {
      reset(code, "password").andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.newPassword").exists());
    }
    reset(code, NEW_PASSWORD).andExpect(status().isNoContent());
  }

  private String lastCode() {
    var match = Pattern.compile("\\b\\d{6}\\b").matcher(this.sent.getLast().textBody());
    assertThat(match.find()).isTrue();
    return match.group();
  }

  private ResultActions send(String path, String body) throws Exception {
    return this.mvc.perform(post("/api/v1/auth/" + path).contentType(MediaType.APPLICATION_JSON).content(body));
  }

  private ResultActions signIn(String password) throws Exception {
    return send("signin", "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(this.email, password));
  }

  private ResultActions forgot(String address) throws Exception {
    return send("forgot-password", "{\"email\":\"%s\"}".formatted(address));
  }

  private ResultActions check(String code) throws Exception {
    return send("verify-reset-code", "{\"email\":\"%s\",\"code\":\"%s\"}".formatted(this.email, code));
  }

  private ResultActions reset(String code, String password) throws Exception {
    return send("reset-password", "{\"email\":\"%s\",\"code\":\"%s\",\"newPassword\":\"%s\"}".formatted(this.email, code, password));
  }
}
