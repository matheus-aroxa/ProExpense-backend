# Tasks

## 1. Recipients and event

- [x] 1.1 Add a repository query for active members of an account excluding one user id, returning name and email; verify with a test covering active, inactive and excluded members (covered by the flow test)
- [x] 1.2 Add the `ExpenseRegistered` event and publish it once from `registerExpense` after saving, for both single and installment registrations; verify with a service test that one event is published per call and none when validation fails

## 2. Email content

- [x] 2.1 Add `email/expense-registered.html` using the existing layout with a details table; verify it renders in a unit test with no unreplaced placeholders
- [x] 2.2 Add `ExpenseRegisteredEmail` building the subject, text and HTML body, formatting the amount with two decimals, showing installments only when more than one, and escaping user values; verify with unit tests for single, installment and markup-in-name cases

## 3. Sending

- [x] 3.1 Add a bounded notification executor and the after-commit listener that hands the work to it that emails each recipient and isolates and logs per-recipient failures without logging bodies or addresses; verify with unit tests where the sender throws for one recipient and the others still get sent
- [x] 3.2 Add an integration test registering an expense with several members (one inactive) and a captured `EmailSender`: assert recipients, one email for an installment purchase, none for the registrant, and none after a rejected registration; verify with `./mvnw test`
- [x] 3.3 Add a test that a failing `EmailSender` still returns 201 and keeps the expense; verify it passes

## 4. Specs

- [x] 4.1 Run `openspec validate notify-members-on-expense --strict` and verify it passes
