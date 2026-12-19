# Proposal

## Why

The project has no spec for accounts, the shared space that owns cards, categories and expenses and decides who may add expenses. This change records how accounts and their members behave today, so later changes can be written as deltas.

## What Changes

- Add a baseline spec for `accounts`: creating an account, adding, activating and deactivating members, listing members, checking access and listing a user's accounts.
- Record known deviations from good practice as known issues in `design.md`. They are not written as requirements.
- No application code, API contract, or database change. Nothing is implemented by this change.

## Capabilities

### New Capabilities
- `accounts`: Describes shared expense accounts, who belongs to them and who has access, as implemented today.

### Modified Capabilities
<!-- None: this is a baseline. -->

## Impact

- Documentation only: adds `openspec/specs/accounts/spec.md` once archived.
- Code the spec describes, unchanged: `AccountController`, `AccountService`, `AccountRepository`, the account and membership entities, `AccountAccessRequest` and related DTOs, migration V1.
