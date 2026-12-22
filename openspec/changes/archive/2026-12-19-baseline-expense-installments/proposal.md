# Proposal

## Why

Credit purchases can be split into installments, and this is the most intricate behavior in the product: amount splitting, two ways to schedule dates and several validation rules. It has no spec today. This change records it as it behaves.

## What Changes

- Add a baseline spec for `expense-installments`: validation of the plan, credit-only rule, one row per installment, amount split, both date schedules and recurrence validation.
- Record known deviations from good practice as known issues in `design.md`. They are not written as requirements.
- No application code, API contract, or database change. Nothing is implemented by this change.

## Capabilities

### New Capabilities
- `expense-installments`: Describes how an expense can be split into dated installments, which rules the plan must follow and how amounts and dates are calculated, as implemented today.

### Modified Capabilities
<!-- None: this is a baseline. -->

## Impact

- Documentation only: adds `openspec/specs/expense-installments/spec.md` once archived.
- Code the spec describes, unchanged: `ExpenseService`, `InstallmentScheduler`, `RecurrenceUnit`, `InstallmentsValidator`, `RecurrenceValidator`, `RegisterExpenseRequest`, `UpdateExpenseRequest`.
