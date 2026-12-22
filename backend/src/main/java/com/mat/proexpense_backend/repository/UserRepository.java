package com.mat.proexpense_backend.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Repository;
import com.mat.proexpense_backend.entitties.User;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

  Optional<User> findUserByEmail(String email);

  Optional<User> findByIdAndEmailVerifiedTrue(UUID id);

  List<User> findAllByEmailVerifiedTrue();

  /** Active members of an account other than the given user. */
  @Query("""
      select new com.mat.proexpense_backend.repository.MemberContact(u.id, u.name, u.email)
      from AccountMember m
      join m.user u
      where m.account.id = :accountId
        and m.isActive = true
        and u.id <> :excludedUserId
      order by u.email
      """)
  List<MemberContact> findActiveMemberContactsExcept(
      @Param("accountId") UUID accountId, @Param("excludedUserId") UUID excludedUserId);

  /** Replaces a pending registration. Returns 0 if the user has been verified in the meantime. */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Transactional
  @Query("update User u set u.name = :name, u.password = :password where u.id = :id and u.emailVerified = false")
  int replacePendingRegistration(@Param("id") UUID id, @Param("name") String name, @Param("password") String password);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query("update User u set u.emailVerified = true where u.id = :id")
  void markEmailVerified(@Param("id") UUID id);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query("update User u set u.password = :password where u.id = :id")
  void updatePassword(@Param("id") UUID id, @Param("password") String password);
}
