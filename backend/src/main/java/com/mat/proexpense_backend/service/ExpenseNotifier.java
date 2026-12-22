package com.mat.proexpense_backend.service;

import java.util.List;
import java.util.concurrent.Executor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import com.mat.proexpense_backend.configuration.NotificationExecutorConfig;
import com.mat.proexpense_backend.email.EmailSender;
import com.mat.proexpense_backend.repository.AccountRepository;
import com.mat.proexpense_backend.repository.MemberContact;
import com.mat.proexpense_backend.repository.UserRepository;

/** Emails the other active members of an account once an expense has been committed. Best effort: failures are logged and dropped. */
@Component
public class ExpenseNotifier {

  private static final Logger logger = LoggerFactory.getLogger(ExpenseNotifier.class);

  private final UserRepository userRepository;
  private final AccountRepository accountRepository;
  private final EmailSender emailSender;
  private final ExpenseRegisteredEmail email;
  private final Executor executor;

  ExpenseNotifier(UserRepository userRepository, AccountRepository accountRepository, EmailSender emailSender,
      ExpenseRegisteredEmail email, @Qualifier(NotificationExecutorConfig.NOTIFICATION_EXECUTOR) Executor executor) {
    this.userRepository = userRepository;
    this.accountRepository = accountRepository;
    this.emailSender = emailSender;
    this.email = email;
    this.executor = executor;
  }

  /** Runs after the commit, then hands the work to the notification pool so the request does not wait for the provider. */
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void onExpenseRegistered(ExpenseRegistered event) {
    try {
      this.executor.execute(() -> this.notifyMembers(event));
    } catch (RuntimeException e) {
      logger.error("Could not schedule the notification for account {}: {}", event.accountId(), e.getMessage());
    }
  }

  public void notifyMembers(ExpenseRegistered event) {
    try {
      List<MemberContact> recipients = this.userRepository.findActiveMemberContactsExcept(event.accountId(), event.registrantId());
      if (recipients.isEmpty()) {
        return;
      }

      String registrantName = this.userRepository.findById(event.registrantId()).map(user -> user.getName()).orElse("A member");
      String accountName = this.accountRepository.findById(event.accountId()).map(account -> account.getName()).orElse("your account");

      for (MemberContact recipient : recipients) {
        try {
          this.emailSender.send(this.email.to(recipient.email(), registrantName, accountName, event));
        } catch (RuntimeException e) {
          logger.error("Could not send the expense notification to user {}: {}", recipient.id(), e.getMessage());
        }
      }
    } catch (RuntimeException e) {
      logger.error("Could not notify the members of account {}: {}", event.accountId(), e.getMessage());
    }
  }
}
