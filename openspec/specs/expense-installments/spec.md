# expense-installments Specification

## Purpose

Describes how an expense can be split into dated installments, which rules the plan must follow and how amounts and dates are calculated, as implemented today.

## Requirements

### Requirement: Installment plan validation
The system SHALL accept an installment count only for expenses marked as in installments, and SHALL require it to be from 2 to 120 in that case. An expense not in installments SHALL have no installment count, or 0.

#### Scenario: Count too low or too high
- **WHEN** a client registers an expense in installments with 1 or with 121 installments
- **THEN** the system responds 400 with the error "Installment purchases must have between 2 and 120 installments" under "installmentsNumber"

#### Scenario: Count on a single expense
- **WHEN** a client registers an expense not in installments with an installment count of 3
- **THEN** the system responds 400 with the error "Single-payment purchases must not specify installments" under "installmentsNumber"

#### Scenario: Count omitted on a single expense
- **WHEN** a client registers an expense not in installments and omits the installment count
- **THEN** the expense is created with installmentsNumber 0

### Requirement: Installments are credit only
The system SHALL accept installments only for credit expenses, both on registration and on update.

#### Scenario: Debit installments
- **WHEN** a client registers an expense in installments with the payment method DEBIT
- **THEN** the system responds 400 with the detail "Only credit purchases can be paid in installments"

#### Scenario: Updating an installment to debit
- **WHEN** a client updates an installment expense to the payment method DEBIT
- **THEN** the system responds 400 with the same detail

### Requirement: One expense per installment
The system SHALL register an installment purchase as one expense per installment, all with the same name, description, owner, account, card, category and payment method, with currentInstallment numbered from 1 and with isInInstallments true and installmentsNumber set. It SHALL respond 201 with the first installment.

#### Scenario: Three installments
- **WHEN** a client registers an expense in 3 installments
- **THEN** three expense rows exist, numbered 1, 2 and 3, and the response is the one numbered 1

#### Scenario: All or nothing
- **WHEN** registering any part of an installment purchase fails
- **THEN** no installment of it is saved

### Requirement: Installment amounts
The system SHALL split the total into amounts rounded down to cents, and SHALL add the remainder to the first installment, so the amounts add up to the total.

#### Scenario: Remainder on the first
- **WHEN** a client registers 100.00 in 3 installments
- **THEN** the amounts are 33.34, 33.33 and 33.33

#### Scenario: Total too small
- **WHEN** a client registers 0.02 in 3 installments
- **THEN** the system responds 400 with the detail "Amount is insufficient for the number of installments"

### Requirement: Installment dates by interval
The system SHALL, by default, date installments one month apart starting on the expense date. A client MAY choose another recurrence unit (DAYS, MONTHS or YEARS) and an interval of 1 to 365. Each date is the expense date plus a multiple of the interval, so a month-end start date is clamped for each month separately.

#### Scenario: Default monthly
- **WHEN** a client registers 3 installments with the date 2026-01-31 and no recurrence
- **THEN** the installments are dated 2026-01-31, 2026-02-28 and 2026-03-31

#### Scenario: Every 10 days
- **WHEN** a client registers 3 installments with the date 2026-01-31, the unit DAYS and the interval 10
- **THEN** the installments are dated 2026-01-31, 2026-02-10 and 2026-02-20

### Requirement: Installment dates by day of month
The system SHALL, when given a day of month from 1 to 31, date the first installment on the expense date and the others on that day in the following months, using the last day of a shorter month. If that day still falls after the expense date in its month, the second installment is in that same month.

#### Scenario: Day after the start
- **WHEN** a client registers 3 installments with the date 2026-01-10 and the day of month 31
- **THEN** the installments are dated 2026-01-10, 2026-01-31 and 2026-02-28

#### Scenario: Day before the start
- **WHEN** a client registers 3 installments with the date 2026-01-31 and the day of month 15
- **THEN** the installments are dated 2026-01-31, 2026-02-15 and 2026-03-15

### Requirement: Recurrence validation
The system SHALL reject a recurrence on an expense that is not in installments, SHALL reject a request that gives both an interval (unit or interval) and a day of month, and SHALL require an interval of 1 to 365 and a day of month of 1 to 31.

#### Scenario: Recurrence on a single expense
- **WHEN** a client registers an expense not in installments with a day of month
- **THEN** the system responds 400 with the error "Single-payment purchases must not specify recurrence" under "recurrenceDayOfMonth"

#### Scenario: Both kinds of recurrence
- **WHEN** a client gives a unit and a day of month together
- **THEN** the system responds 400 with the error "Specify recurrence by interval or by fixed day, not both" under "recurrenceDayOfMonth"

#### Scenario: Out of range
- **WHEN** a client gives the interval 0 or the day of month 32
- **THEN** the system responds 400 with the errors "Recurrence interval must be greater than zero" under "recurrenceInterval" or "Recurrence day must be between 1 and 31" under "recurrenceDayOfMonth"

### Requirement: Installments are handled one by one
The system SHALL treat every installment as an independent expense when it is read, updated or deleted. Updating or deleting one does not change the others.

#### Scenario: Delete one installment
- **WHEN** a client deletes one installment of a 3-installment purchase
- **THEN** the system responds 204 and the other two installments remain

#### Scenario: Update one installment
- **WHEN** a client updates the amount of one installment
- **THEN** only that expense changes and the other amounts are not recalculated
