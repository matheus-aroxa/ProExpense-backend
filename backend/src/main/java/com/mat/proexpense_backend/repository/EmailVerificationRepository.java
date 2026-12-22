package com.mat.proexpense_backend.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.mat.proexpense_backend.entitties.EmailVerification;
import jakarta.persistence.LockModeType;

public interface EmailVerificationRepository extends JpaRepository<EmailVerification, UUID> {

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select v from EmailVerification v where v.userId = :userId")
  Optional<EmailVerification> findForUpdate(@Param("userId") UUID userId);

  /** Claims one attempt in a single statement, so parallel guesses can't exceed the maximum. */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query("update EmailVerification v set v.attempts = v.attempts + 1 where v.userId = :userId and v.attempts < :max")
  int claimAttempt(@Param("userId") UUID userId, @Param("max") int max);

  /** Returns 0 if the code was already used or replaced. */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query("delete from EmailVerification v where v.userId = :userId and v.codeHash = :codeHash")
  int consume(@Param("userId") UUID userId, @Param("codeHash") String codeHash);
}
