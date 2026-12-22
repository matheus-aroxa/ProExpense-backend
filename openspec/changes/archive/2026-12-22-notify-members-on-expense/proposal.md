# Proposal

## Why

Accounts are shared by several members, but nobody finds out when someone else records spending. Members only see it by opening the app. An email when an expense is registered keeps everyone on the account informed.

## What Changes

- When an expense is registered, the system emails every other active member of the expense's account.
- The registrant is not emailed.
- An expense in installments sends one email for the whole purchase, not one per installment.
- The email follows the supplied design: who added it, the account, the expense name, description and total amount, and a "View in ProExpense" button. For installments it also states the number of installments.
- Sending never changes the result of registering the expense: a provider failure is logged and the registration still succeeds.
- Updating or deleting an expense does not send anything.
- Income is out of scope: the backend has no income feature today. It can reuse the same mechanism when it is built.

## Capabilities

### New Capabilities
- `expense-notifications`: Which members are emailed when an expense is registered, what the email says, and the guarantee that email problems never block registration.

### Modified Capabilities

## Impact

- Backend: `ExpenseService.registerExpense`, a new notification component, a new email template, a repository query for active members of an account, and an async executor.
- New setting `FRONTEND_URL` (optional, default `http://localhost:4200`) for the email button.
- Reuses the existing `EmailSender` and its providers (Brevo, log). No new dependency, no database migration, no API change.
- Registration with a Brevo provider issues one extra provider call per recipient, made after the transaction commits and off the request thread.
