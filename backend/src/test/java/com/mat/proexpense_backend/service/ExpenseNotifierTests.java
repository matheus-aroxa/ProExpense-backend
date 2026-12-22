package com.mat.proexpense_backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import com.mat.proexpense_backend.email.EmailDeliveryException;
import com.mat.proexpense_backend.email.EmailMessage;
import com.mat.proexpense_backend.email.EmailSender;
import com.mat.proexpense_backend.entitties.Account;
import com.mat.proexpense_backend.entitties.User;
import com.mat.proexpense_backend.enums.PaymentMethod;
import com.mat.proexpense_backend.repository.AccountRepository;
import com.mat.proexpense_backend.repository.MemberContact;
import com.mat.proexpense_backend.repository.UserRepository;

class ExpenseNotifierTests {

  private final UserRepository users = mock(UserRepository.class);
  private final AccountRepository accounts = mock(AccountRepository.class);
  private final EmailSender sender = mock(EmailSender.class);
  private final Executor inline = Runnable::run;
  private final UUID accountId = UUID.randomUUID();
  private final UUID registrantId = UUID.randomUUID();
  private final ExpenseRegistered event = new ExpenseRegistered(this.accountId, this.registrantId, "Groceries", null,
      new BigDecimal("10.00"), PaymentMethod.DEBIT, LocalDate.of(2031, 1, 1), 0);

  private ExpenseNotifier notifier(Executor executor) {
    return new ExpenseNotifier(this.users, this.accounts, this.sender, new ExpenseRegisteredEmail(Clock.systemUTC(), "http://localhost:4200"), executor);
  }

  private void givenMembers(MemberContact... contacts) {
    User registrant = new User();
    registrant.setName("Ana");
    Account account = new Account();
    account.setName("Home");
    when(this.users.findActiveMemberContactsExcept(this.accountId, this.registrantId)).thenReturn(List.of(contacts));
    when(this.users.findById(this.registrantId)).thenReturn(Optional.of(registrant));
    when(this.accounts.findById(this.accountId)).thenReturn(Optional.of(account));
  }

  private static MemberContact contact(String email) {
    return new MemberContact(UUID.randomUUID(), "Member", email);
  }

  @Test
  void emailsEachRecipient() {
    givenMembers(contact("a@example.com"), contact("b@example.com"));

    this.notifier(this.inline).onExpenseRegistered(this.event);

    ArgumentCaptor<EmailMessage> sent = ArgumentCaptor.forClass(EmailMessage.class);
    verify(this.sender, org.mockito.Mockito.times(2)).send(sent.capture());
    assertThat(sent.getAllValues()).extracting(EmailMessage::to).containsExactly("a@example.com", "b@example.com");
  }

  @Test
  void sendsNothingWhenThereIsNoOneToTell() {
    givenMembers();

    this.notifier(this.inline).onExpenseRegistered(this.event);

    verify(this.sender, never()).send(any());
  }

  @Test
  void aFailingRecipientDoesNotStopTheOthers() {
    givenMembers(contact("a@example.com"), contact("b@example.com"), contact("c@example.com"));
    doThrow(new EmailDeliveryException("boom")).when(this.sender).send(org.mockito.ArgumentMatchers.argThat(m -> m.to().equals("b@example.com")));

    this.notifier(this.inline).onExpenseRegistered(this.event);

    verify(this.sender, org.mockito.Mockito.times(3)).send(any());
  }

  @Test
  void aFailingLookupIsContained() {
    when(this.users.findActiveMemberContactsExcept(this.accountId, this.registrantId)).thenThrow(new IllegalStateException("db down"));

    this.notifier(this.inline).onExpenseRegistered(this.event);

    verify(this.sender, never()).send(any());
  }

  @Test
  void aFullQueueIsContained() {
    Executor full = task -> {
      throw new RejectedExecutionException("full");
    };

    this.notifier(full).onExpenseRegistered(this.event);

    verify(this.sender, never()).send(any());
  }

  @Test
  void doesNotSendOnTheCallingThread() {
    givenMembers(contact("a@example.com"));
    Executor deferred = task -> {
    };

    this.notifier(deferred).onExpenseRegistered(this.event);

    verify(this.sender, never()).send(any());
  }
}
