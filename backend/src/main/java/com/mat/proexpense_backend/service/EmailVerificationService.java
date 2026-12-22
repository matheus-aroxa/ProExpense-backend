package com.mat.proexpense_backend.service;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import com.mat.proexpense_backend.email.EmailSender;
import com.mat.proexpense_backend.entitties.EmailVerification;
import com.mat.proexpense_backend.entitties.User;
import com.mat.proexpense_backend.repository.EmailVerificationRepository;
import com.mat.proexpense_backend.repository.UserRepository;

@Service
public class EmailVerificationService {

  static final Duration CODE_LIFETIME = Duration.ofMinutes(15);
  static final Duration RESEND_COOLDOWN = Duration.ofSeconds(60);
  static final Duration SEND_WINDOW = Duration.ofHours(24);
  static final int MAX_SENDS_PER_WINDOW = 5;
  static final int MAX_ATTEMPTS = 5;

  private static final Logger logger = LoggerFactory.getLogger(EmailVerificationService.class);

  private final EmailVerificationRepository repository;
  private final UserRepository userRepository;
  private final PasswordEncoder encoder;
  private final EmailSender emailSender;
  private final VerificationEmail verificationEmail;
  private final TransactionTemplate transaction;
  private final Clock clock;
  private final SecureRandom random = new SecureRandom();

  public EmailVerificationService(EmailVerificationRepository repository, UserRepository userRepository,
      PasswordEncoder encoder, EmailSender emailSender, VerificationEmail verificationEmail, TransactionTemplate transaction,
      Clock clock) {
    this.repository = repository;
    this.userRepository = userRepository;
    this.encoder = encoder;
    this.emailSender = emailSender;
    this.verificationEmail = verificationEmail;
    this.transaction = transaction;
    this.clock = clock;
  }

  /** Sends a new code unless the user has reached a sending limit. Never fails because of the provider. */
  public void sendCode(User user) {
    String code = "%06d".formatted(this.random.nextInt(1_000_000));
    String codeHash = this.encoder.encode(code);

    // Committed before sending, so no transaction is held while the provider answers
    Optional<Issued> issued = this.transaction.execute(status -> this.store(user.getId(), codeHash));
    if (issued.isEmpty()) {
      return;
    }

    try {
      this.emailSender.send(this.verificationEmail.to(user.getEmail(), code));
    } catch (RuntimeException e) {
      logger.error("Could not send the verification code to user {}: {}", user.getId(), e.getMessage());
      this.transaction.executeWithoutResult(status -> this.undo(user.getId(), codeHash, issued.get().previous()));
    }
  }

  /** Uses up the code and marks its owner as verified. Every failure looks the same to the caller. */
  public User verify(String email, String code) {
    User user = this.userRepository.findUserByEmail(email)
        .filter(found -> !found.isEmailVerified())
        .orElseThrow(EmailVerificationService::invalidCode);
    UUID userId = user.getId();

    // Its own transaction: a wrong code must still count after the error is thrown
    int claimed = this.transaction.execute(status -> this.repository.claimAttempt(userId, MAX_ATTEMPTS));
    if (claimed == 0) {
      throw invalidCode();
    }

    EmailVerification pending = this.repository.findById(userId).orElseThrow(EmailVerificationService::invalidCode);
    if (!this.clock.instant().isBefore(pending.getExpiresAt()) || !this.encoder.matches(code, pending.getCodeHash())) {
      throw invalidCode();
    }

    this.transaction.executeWithoutResult(status -> {
      if (this.repository.consume(userId, pending.getCodeHash()) == 0) {
        throw invalidCode();
      }
      this.userRepository.markEmailVerified(userId);
    });

    return user;
  }

  private Optional<Issued> store(UUID userId, String codeHash) {
    Instant now = this.clock.instant();
    EmailVerification pending = this.repository.findForUpdate(userId).orElse(null);
    EmailVerification previous = pending == null ? null : pending.copy();

    if (pending == null) {
      pending = new EmailVerification();
      pending.setUserId(userId);
      pending.setWindowStartedAt(now);
    } else if (now.isBefore(pending.getLastSentAt().plus(RESEND_COOLDOWN))) {
      return Optional.empty();
    } else if (!now.isBefore(pending.getWindowStartedAt().plus(SEND_WINDOW))) {
      pending.setWindowStartedAt(now);
      pending.setSendsInWindow(0);
    }

    if (pending.getSendsInWindow() >= MAX_SENDS_PER_WINDOW) {
      return Optional.empty();
    }

    pending.setCodeHash(codeHash);
    pending.setExpiresAt(now.plus(CODE_LIFETIME));
    pending.setAttempts(0);
    pending.setLastSentAt(now);
    pending.setSendsInWindow(pending.getSendsInWindow() + 1);
    this.repository.save(pending);

    return Optional.of(new Issued(previous));
  }

  /** A code that never left doesn't count: the earlier one, and the limits, come back. */
  private void undo(UUID userId, String codeHash, EmailVerification previous) {
    this.repository.findForUpdate(userId)
        .filter(current -> current.getCodeHash().equals(codeHash))
        .ifPresent(current -> {
          if (previous == null) {
            this.repository.delete(current);
          } else {
            this.repository.save(previous);
          }
        });
  }

  private static ResponseStatusException invalidCode() {
    return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired verification code");
  }

  private record Issued(EmailVerification previous) {
  }
}
