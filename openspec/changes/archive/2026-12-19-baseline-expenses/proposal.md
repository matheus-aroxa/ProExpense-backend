# Proposal

## Why

The project has no spec for expenses, the core of the product. This change records how single expenses are registered, read, updated and deleted today. Installment purchases are covered by the `expense-installments` baseline.

## What Changes

- Add a baseline spec for `expenses`: registration, validation, the account, card and category rules, lookup, update and deletion.
- Record known deviations from good practice as known issues in `design.md`. They are not written as requirements.
- No application code, API contract, or database change. Nothing is implemented by this change.

## Capabilities

### New Capabilities
- `expenses`: Describes how expenses are recorded against an account, a card and an optional category, as implemented today.

### Modified Capabilities
<!-- None: this is a baseline. -->

## Impact

- Documentation only: adds `openspec/specs/expenses/spec.md` once archived.
- Code the spec describes, unchanged: `ExpenseController`, `ExpenseService`, `ExpenseRepository`, the expense entity, `PaymentMethod`, `RegisterExpenseRequest`, `UpdateExpenseRequest`, `ExpenseResponse`, migration V1.
