package com.mat.proexpense_backend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
import com.mat.proexpense_backend.configuration.JwtUtil;
import com.mat.proexpense_backend.email.EmailDeliveryException;
import com.mat.proexpense_backend.email.EmailMessage;
import com.mat.proexpense_backend.email.EmailSender;
import com.mat.proexpense_backend.entitties.User;
import com.mat.proexpense_backend.repository.UserRepository;

/** Runs against the configured database. Every test is rolled back. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class EmailVerificationFlowTests {

  private static final String PASSWORD = "secret-123";
  private static final String INVALID_CODE = "Invalid or expired verification code";

  @Autowired
  private MockMvc mvc;

  @Autowired
  private UserRepository users;

  @Autowired
  private JwtUtil jwtUtil;

  @MockitoBean
  private EmailSender emailSender;

  @MockitoBean
  private Clock clock;

  private final List<EmailMessage> sent = new ArrayList<>();
  private final String email = "flow-" + UUID.randomUUID() + "@example.com";
  private Instant now = Instant.parse("2030-01-01T00:00:00Z");

  @BeforeEach
  void setUp() {
    org.mockito.Mockito.when(this.clock.instant()).thenAnswer(call -> this.now);
    doAnswer(call -> this.sent.add(call.getArgument(0))).when(this.emailSender).send(any());
  }

  @Test
  void signUpSendsACodeAndSignInIsRefusedUntilItIsVerified() throws Exception {
    signUp("Jane", this.email.toUpperCase(), PASSWORD).andExpect(status().isCreated())
        .andExpect(jsonPath("$.email").value(this.email))
        .andExpect(jsonPath("$.password").doesNotExist());
    assertThat(this.sent).singleElement().extracting(EmailMessage::to).isEqualTo(this.email);

    signIn(PASSWORD).andExpect(status().isForbidden()).andExpect(jsonPath("$.detail").value("Email not verified"))
        .andExpect(jsonPath("$.token").doesNotExist());
    signIn("wrong-123").andExpect(status().isUnauthorized());

    verifyCode(lastCode()).andExpect(status().isOk())
        .andExpect(jsonPath("$.token").isNotEmpty())
        .andExpect(jsonPath("$.type").value("Bearer"))
        .andExpect(jsonPath("$.refreshToken").isNotEmpty());
    signIn(PASSWORD).andExpect(status().isOk());

    // Used code, verified email and unknown email look the same
    verifyCode(lastCode()).andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").value(INVALID_CODE));
    send("verify-email", "{\"email\":\"nobody@example.com\",\"code\":\"000000\"}")
        .andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").value(INVALID_CODE));
    signUp("Jane", this.email, PASSWORD).andExpect(status().isConflict())
        .andExpect(jsonPath("$.detail").value("Email already registered"));
    resend().andExpect(status().isNoContent());
    assertThat(this.sent).hasSize(1);
  }

  @Test
  void signingUpAgainReplacesThePendingRegistration() throws Exception {
    signUp("Jane", this.email, PASSWORD);
    UUID id = user().getId();

    // Within the cooldown: replaced, nothing sent, the code stays valid
    signUp("Janet", this.email, "other-123").andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(id.toString()));
    assertThat(this.sent).hasSize(1);
    assertThat(user().getName()).isEqualTo("Janet");

    verifyCode(lastCode()).andExpect(status().isOk());
    signIn("other-123").andExpect(status().isOk());
    signIn(PASSWORD).andExpect(status().isUnauthorized());
  }

  @Test
  void onlyTheLatestCodeWorksAndItExpires() throws Exception {
    signUp("Jane", this.email, PASSWORD);
    String first = lastCode();

    this.now = this.now.plusSeconds(60);
    resend().andExpect(status().isNoContent());
    assertThat(this.sent).hasSize(2);
    if (!first.equals(lastCode())) {
      verifyCode(first).andExpect(status().isBadRequest());
    }

    this.now = this.now.plus(Duration.ofMinutes(15));
    verifyCode(lastCode()).andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").value(INVALID_CODE));
  }

  @Test
  void fiveWrongAttemptsKillTheCode() throws Exception {
    signUp("Jane", this.email, PASSWORD);
    String wrong = lastCode().equals("000000") ? "111111" : "000000";

    for (int attempt = 0; attempt < 5; attempt++) {
      verifyCode(wrong).andExpect(status().isBadRequest());
    }
    verifyCode(lastCode()).andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").value(INVALID_CODE));

    this.now = this.now.plusSeconds(60);
    resend();
    verifyCode(lastCode()).andExpect(status().isOk());
  }

  @Test
  void theFifthAttemptCanStillSucceed() throws Exception {
    signUp("Jane", this.email, PASSWORD);
    String wrong = lastCode().equals("000000") ? "111111" : "000000";

    for (int attempt = 0; attempt < 4; attempt++) {
      verifyCode(wrong).andExpect(status().isBadRequest());
    }
    verifyCode(lastCode()).andExpect(status().isOk());
  }

  @Test
  void sendsAreLimitedPerMinuteAndPerDay() throws Exception {
    signUp("Jane", this.email, PASSWORD);
    this.now = this.now.plusSeconds(59);
    resend().andExpect(status().isNoContent());
    assertThat(this.sent).hasSize(1);

    for (int i = 0; i < 6; i++) {
      this.now = this.now.plusSeconds(61);
      resend().andExpect(status().isNoContent());
    }
    signUp("Jane", this.email, PASSWORD).andExpect(status().isCreated());
    assertThat(this.sent).hasSize(5);

    this.now = this.now.plus(Duration.ofHours(24));
    resend();
    assertThat(this.sent).hasSize(6);
  }

  @Test
  void aFailedSendDoesNotCountAndKeepsTheEarlierCode() throws Exception {
    doThrow(new EmailDeliveryException("down")).when(this.emailSender).send(any());
    signUp("Jane", this.email, PASSWORD).andExpect(status().isCreated());

    // Allowed immediately
    doAnswer(call -> this.sent.add(call.getArgument(0))).when(this.emailSender).send(any());
    resend();
    assertThat(this.sent).hasSize(1);
    String delivered = lastCode();

    this.now = this.now.plusSeconds(61);
    doThrow(new EmailDeliveryException("down")).when(this.emailSender).send(any());
    resend().andExpect(status().isNoContent());
    verifyCode(delivered).andExpect(status().isOk());
  }

  @Test
  void invalidInputIsReportedByField() throws Exception {
    send("verify-email", "{\"code\":\"12ab\"}").andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors.email").exists())
        .andExpect(jsonPath("$.errors.code").exists());
    send("resend-verification", "{}").andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.email").exists());
    send("resend-verification", "{\"email\":\"nobody@example.com\"}").andExpect(status().isNoContent());
    verify(this.emailSender, never()).send(any());
  }

  @Test
  void unverifiedUsersAreUnavailable() throws Exception {
    User caller = new User();
    caller.setName("Caller");
    caller.setEmail("caller-" + this.email);
    caller.setPassword("x");
    caller.setEmailVerified(true);
    this.users.saveAndFlush(caller);
    this.authorization = "Bearer " + this.jwtUtil.generateToken(caller.getEmail());

    signUp("Jane", this.email, PASSWORD);
    UUID id = user().getId();

    this.mvc.perform(get("/api/v1/users/" + id).header("Authorization", this.authorization)).andExpect(status().isNotFound())
        .andExpect(jsonPath("$.detail").value("User not found"));
    this.mvc.perform(get("/api/v1/users").header("Authorization", this.authorization)).andExpect(jsonPath("$[?(@.email == '" + this.email + "')]").isEmpty());
    createAccount(id).andExpect(status().isNotFound()).andExpect(jsonPath("$.detail").value("User not found"));

    verifyCode(lastCode()).andExpect(status().isOk());
    this.mvc.perform(get("/api/v1/users/" + id).header("Authorization", this.authorization)).andExpect(status().isOk());
    this.mvc.perform(get("/api/v1/users").header("Authorization", this.authorization)).andExpect(jsonPath("$[?(@.email == '" + this.email + "')]").isNotEmpty());
    createAccount(id).andExpect(status().isOk());

    String owner = createdAccountId;
    signUp("Other", "other-" + this.email, PASSWORD);
    UUID pending = this.users.findUserByEmail("other-" + this.email).orElseThrow().getId();
    this.mvc.perform(post("/api/v1/accounts/users").header("Authorization", this.authorization).contentType(MediaType.APPLICATION_JSON)
        .content("{\"accountId\":\"" + owner + "\",\"userId\":\"" + pending + "\"}"))
        .andExpect(status().isNotFound()).andExpect(jsonPath("$.detail").value("User not found"));
    verify(this.emailSender, atLeast(2)).send(any());
  }

  private String createdAccountId;
  private String authorization;

  private ResultActions createAccount(UUID ownerId) throws Exception {
    ResultActions result = this.mvc.perform(post("/api/v1/accounts").header("Authorization", this.authorization).contentType(MediaType.APPLICATION_JSON)
        .content("{\"name\":\"Home\",\"ownerId\":\"" + ownerId + "\"}"));
    var match = Pattern.compile("\"id\":\"([0-9a-f-]{36})\"").matcher(result.andReturn().getResponse().getContentAsString());
    if (result.andReturn().getResponse().getStatus() == 200 && match.find()) {
      this.createdAccountId = match.group(1);
    }
    return result;
  }

  private User user() {
    return this.users.findUserByEmail(this.email).orElseThrow();
  }

  private String lastCode() {
    var match = Pattern.compile("\\b\\d{6}\\b").matcher(this.sent.getLast().textBody());
    assertThat(match.find()).isTrue();
    return match.group();
  }

  private ResultActions send(String path, String body) throws Exception {
    return this.mvc.perform(post("/api/v1/auth/" + path).contentType(MediaType.APPLICATION_JSON).content(body));
  }

  private ResultActions signUp(String name, String address, String password) throws Exception {
    return send("signup", "{\"name\":\"%s\",\"email\":\"%s\",\"password\":\"%s\"}".formatted(name, address, password));
  }

  private ResultActions signIn(String password) throws Exception {
    return send("signin", "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(this.email, password));
  }

  private ResultActions verifyCode(String code) throws Exception {
    return send("verify-email", "{\"email\":\"%s\",\"code\":\"%s\"}".formatted(this.email, code));
  }

  private ResultActions resend() throws Exception {
    return send("resend-verification", "{\"email\":\"%s\"}".formatted(this.email));
  }
}
