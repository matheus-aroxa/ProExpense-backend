# Design

## Context

`ExpenseService.registerExpense` is `@Transactional` and saves either one expense or a list of installments. `AccountMember` has an `isActive` flag and links a `User` to an `Account`. Emails go through the `EmailSender` interface (Brevo or log); existing email builders (`VerificationEmail`, `PasswordResetEmail`) load an HTML template from `resources/email` and return an `EmailMessage`. Brevo calls are synchronous and have a timeout. The project has no async setup today. See proposal.md for scope.

## Goals / Non-Goals

**Goals:**
- Send only after the data is committed, so nobody is told about an expense that was rolled back.
- Keep the request fast and unaffected by provider failures.

**Non-Goals:**
- Retries, queues or delivery tracking: a failed email is logged and dropped.
- Per-user opt-out settings.
- Income, and notifications on update or delete.

## Decisions

**Publish an event, listen after commit.** `registerExpense` publishes an `ExpenseRegistered` event (account id, registrant id, expense name, total amount, payment method, date, installments number) through Spring's `ApplicationEventPublisher`. A listener annotated `@TransactionalEventListener(phase = AFTER_COMMIT)` handles it. It is published once per registration, after the save, which gives one email per purchase for installments with no extra logic. Alternative: call the notifier directly inside the transaction. Rejected because an email could go out for a registration that later rolls back, and the service would depend on email.

**Run the listener asynchronously.** Add a small bounded `ThreadPoolTaskExecutor` bean for notifications; the after-commit listener hands the work to it explicitly instead of using `@Async`, so no `@EnableAsync` is needed and tests can swap in an inline executor. A slow Brevo call then never delays the 201. Alternative: send inline after commit. Rejected because N recipients times the provider timeout would sit on the request thread.

**The event carries values, not entities.** The listener runs outside the transaction and thread, where lazy entities would fail. The event holds plain values. The listener looks up the registrant's name, the account name and the recipients in its own read.

**Recipients by query.** Add `UserRepository` (or `AccountMemberRepository`) query returning active members of an account, excluding the registrant id, selecting email and name only.

**One email builder, same template style.** `ExpenseRegisteredEmail` follows `PasswordResetEmail`: constants for copy, a dedicated template `email/expense-registered.html` that follows the supplied preview design (title, account line, expense card, "View in ProExpense" button), and `HtmlUtils.htmlEscape` on every user value. Amounts are shown as `R$ 0.00`. The button links to `app.frontend-url` (env `FRONTEND_URL`, default `http://localhost:4200`) plus `/transactions`. The preview has no payment method or date, so they are left out; installments are added under the amount only when there is more than one. Alternative: reuse `code-email.html`. Rejected because it is built around a single code.

**Failure isolation per recipient.** The listener catches `RuntimeException` around each `send`, logs the recipient's user id and the exception message (never the body or address list), and continues.

## Risks / Trade-offs

- [Lost email on crash or provider outage, no retry] → Accepted; notifications are best effort. Logged for diagnosis.
- [Large accounts produce many sends per registration] → Accounts are small (family or team); the executor queue is bounded and rejects are logged, not thrown.
- [Recipient emails in logs are personal data] → Log user ids only.
- [Tests relying on a transaction rollback never see AFTER_COMMIT] → The flow test records the published event and hands it to the notifier directly, with a captured `EmailSender`.
