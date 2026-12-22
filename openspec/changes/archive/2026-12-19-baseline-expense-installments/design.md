# Design

## Context

This change documents existing behavior and implements nothing. The `expense-installments` spec describes what the code does today. It is not a statement of what it should do. See proposal.md for why.

Current shape of the system:
- A purchase in installments is stored as N separate expense rows. Nothing but matching values links them.
- The date schedule is calculated at registration only. Updates never touch it.
- General expense rules are in the `expenses` baseline. This spec adds only what is specific to installments.

## Goals / Non-Goals

**Goals:**
- Give later changes a baseline to write deltas against.
- Keep every known deviation visible, in one place, with an identifier that later changes can cite.


**Non-Goals:**
- Fixing any known issue below. Each fix is its own change with a delta spec.

## Decisions

- **Spec as-is, issues recorded here.** The spec describes the code's actual behavior. Known deviations are not written as requirements, so spec and code agree. They are listed below and not in the spec because the spec-driven schema has no known-issues section.
- **Spec avoids implementation names.** Class names, libraries and table layout live in this document, not in the spec.
- **Dates are described by example.** The rounding and clamping rules are easiest to check with concrete dates, so each date scenario gives the expected dates.

## Verification

On 2026-12-17 the scenarios were run by hand against a local copy of the app on a throwaway database. Scenarios that were not run, because they were derived from reading the code only:

- The all-or-nothing scenario was not run. It follows from the registration running in one transaction.
- The unit YEARS and the case "interval of 365" were not run.
- Updating a debit expense into installments is not possible, since updates cannot start a plan.

## Known Issues

Observed on 2026-12-17. Each one is current behavior that a future change may want to alter.

| ID | Issue | Evidence |
|----|-------|----------|
| KI-1 | Installments are not linked to each other. There is no plan id, so the siblings of an installment can only be found by matching name, card and dates. | From code, not run |
| KI-2 | Updating or deleting one installment leaves the others, and an updated amount is not re-split. The total of a plan can drift. | Verified |
| KI-3 | The registration response is only the first installment, with no hint about the others. | From code, not run |
| KI-4 | The update request has no installment or recurrence fields, so the plan can't be changed after registration. | From code, not run |
| KI-5 | A unit without an interval defaults the interval to 1, and an interval without a unit defaults the unit to MONTHS. Neither default is documented in the API. | From code, not run |
| KI-6 | Month-end dates are computed from the start date for each installment, not step by step, so a 31st returns after a short month. This is what the spec describes, but it may surprise users. | Verified |
| KI-7 | The recurrence interval is limited to 365 whatever the unit, so YEARS allows up to 365 years. | From code, not run |
| KI-8 | The request flag is named isInInstallments in JSON, with the "is" prefix. | Verified |

## Risks / Trade-offs

- [Spec drifts from code over time] → Archive this change, then use delta specs for every behavior change so the spec stays the source of truth.
- [Scenarios untested by automation] → There are no automated tests beyond `contextLoads`. A later change can add tests per scenario.
- [A reader mistakes the spec for approval of the issues] → The known issues live in this document and are cited by id. Keep this change in the archive.

