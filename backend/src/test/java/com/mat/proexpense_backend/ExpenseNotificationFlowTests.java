package com.mat.proexpense_backend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEvent;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.mat.proexpense_backend.dto.request.RegisterExpenseRequest;
import com.mat.proexpense_backend.email.EmailDeliveryException;
import com.mat.proexpense_backend.email.EmailMessage;
import com.mat.proexpense_backend.email.EmailSender;
import com.mat.proexpense_backend.entitties.Account;
import com.mat.proexpense_backend.entitties.AccountMember;
import com.mat.proexpense_backend.entitties.Card;
import com.mat.proexpense_backend.entitties.User;
import com.mat.proexpense_backend.enums.CardPaymentMethod;
import com.mat.proexpense_backend.enums.PaymentMethod;
import com.mat.proexpense_backend.repository.AccountRepository;
import com.mat.proexpense_backend.repository.CardRepository;
import com.mat.proexpense_backend.repository.UserRepository;
import com.mat.proexpense_backend.service.ExpenseNotifier;
import com.mat.proexpense_backend.service.ExpenseRegistered;
import com.mat.proexpense_backend.service.ExpenseService;

/**
 * Runs against the configured database and rolls back. A rolled back test never reaches the commit, so the
 * "after commit" step is played by handing the recorded event to the notifier.
 */
@SpringBootTest
@Transactional
@RecordApplicationEvents
class ExpenseNotificationFlowTests {

  @Autowired private ExpenseService expenses;
  @Autowired private ExpenseNotifier notifier;
  @Autowired private UserRepository users;
  @Autowired private AccountRepository accounts;
  @Autowired private CardRepository cards;
  @Autowired private ApplicationEvents events;

  @MockitoBean private EmailSender emailSender;

  private final List<EmailMessage> sent = new ArrayList<>();
  private User ana;
  private User bob;
  private User inactive;
  private User outsider;
  private Account account;
  private Card card;

  @BeforeEach
  void setUp() {
    doAnswer(call -> this.sent.add(call.getArgument(0))).when(this.emailSender).send(any());

    this.ana = user("ana");
    this.bob = user("bob");
    this.inactive = user("inactive");
    this.outsider = user("outsider");

    Account newAccount = new Account();
    newAccount.setName("Home");
    newAccount.setOwner(this.ana);
    newAccount.addMember(this.ana);
    newAccount.addMember(this.bob);
    AccountMember dormant = newAccount.addMember(this.inactive);
    dormant.setActive(false);
    this.account = this.accounts.saveAndFlush(newAccount);

    Card newCard = new Card();
    newCard.setOwner(this.ana);
    newCard.setAccount(this.account);
    newCard.setName("Visa");
    newCard.setPaymentMethod(CardPaymentMethod.BOTH);
    this.card = this.cards.saveAndFlush(newCard);
  }

  private User user(String prefix) {
    User user = new User();
    user.setName(prefix);
    user.setEmail(prefix + "-" + UUID.randomUUID() + "@example.com");
    user.setPassword("x");
    user.setEmailVerified(true);
    return this.users.saveAndFlush(user);
  }

  private RegisterExpenseRequest request(UUID ownerId, boolean installments, PaymentMethod method) {
    return new RegisterExpenseRequest("Groceries", null, new BigDecimal("600.00"), method, LocalDate.of(2031, 1, 10), ownerId,
        this.account.getId(), null, this.card.getId(), installments, installments ? 6 : 0, null, null, null);
  }

  private List<ExpenseRegistered> published() {
    return this.events.stream(ExpenseRegistered.class).toList();
  }

  private void deliver() {
    this.published().forEach(this.notifier::notifyMembers);
  }

  @Test
  void onlyTheOtherActiveMembersAreEmailed() {
    this.expenses.registerExpense(request(this.ana.getId(), false, PaymentMethod.DEBIT));
    deliver();

    assertThat(this.published()).hasSize(1);
    assertThat(this.sent).singleElement().satisfies(message -> {
      assertThat(message.to()).isEqualTo(this.bob.getEmail());
      assertThat(message.textBody()).contains("ana added an expense", "Home", "Groceries", "600.00");
    });
  }

  @Test
  void anInstallmentPurchaseSendsOneEmailPerRecipient() {
    this.expenses.registerExpense(request(this.ana.getId(), true, PaymentMethod.CREDIT));
    deliver();

    assertThat(this.published()).singleElement().extracting(ExpenseRegistered::installmentsNumber).isEqualTo(6);
    assertThat(this.sent).singleElement().satisfies(message -> assertThat(message.textBody()).contains("in 6 installments"));
  }

  @Test
  void aRejectedRegistrationPublishesNothing() {
    assertThatThrownBy(() -> this.expenses.registerExpense(request(this.outsider.getId(), false, PaymentMethod.DEBIT)))
        .isInstanceOf(ResponseStatusException.class);
    assertThatThrownBy(() -> this.expenses.registerExpense(request(this.ana.getId(), true, PaymentMethod.DEBIT)))
        .isInstanceOf(ResponseStatusException.class);

    assertThat(this.published()).isEmpty();
    assertThat(this.sent).isEmpty();
  }

  @Test
  void deletingPublishesNothing() {
    UUID id = this.expenses.registerExpense(request(this.ana.getId(), false, PaymentMethod.DEBIT)).id();
    long before = this.published().size();

    this.expenses.deleteExpense(id);

    assertThat(this.published()).hasSize((int) before);
  }

  @Test
  void aFailingProviderDoesNotBreakRegistration() {
    doAnswer(call -> {
      throw new EmailDeliveryException("provider down");
    }).when(this.emailSender).send(any());

    assertThat(this.expenses.registerExpense(request(this.ana.getId(), false, PaymentMethod.DEBIT))).isNotNull();
    deliver();

    assertThat(this.sent).isEmpty();
  }
}
