# Proposal

## Why

The project has no spec for cards, which expenses are charged to. This change records how they behave today, including the payment-method rules other features depend on.

## What Changes

- Add a baseline spec for `cards`: registering, updating and looking up cards, the payment-method support rules and the guard on changing it.
- Record known deviations from good practice as known issues in `design.md`. They are not written as requirements.
- No application code, API contract, or database change. Nothing is implemented by this change.

## Capabilities

### New Capabilities
- `cards`: Describes payment cards that expenses are charged to, including which payment methods each card supports, as implemented today.

### Modified Capabilities
<!-- None: this is a baseline. -->

## Impact

- Documentation only: adds `openspec/specs/cards/spec.md` once archived.
- Code the spec describes, unchanged: `CardController`, `CardService`, `CardRepository`, the card entity, `CardPaymentMethod`, its DTOs, migration V1.
