package com.mat.proexpense_backend.entitties;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

/** The pending password reset code of a verified user, and how many were sent to them. */
@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PasswordReset {

  @Id
  private UUID userId;

  @ToString.Exclude
  @Column(nullable = false)
  private String codeHash;

  @Column(nullable = false)
  private Instant expiresAt;

  private int attempts;

  @Column(nullable = false)
  private Instant lastSentAt;

  @Column(nullable = false)
  private Instant windowStartedAt;

  private int sendsInWindow;

  public PasswordReset copy() {
    return new PasswordReset(userId, codeHash, expiresAt, attempts, lastSentAt, windowStartedAt, sendsInWindow);
  }
}
