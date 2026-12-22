# Proposal

## Why

The project has no spec for categories, which label expenses inside an account. This change records how they behave today.

## What Changes

- Add a baseline spec for `categories`: registering, renaming, deactivating and looking up categories, and the per-account name rule.
- Record known deviations from good practice as known issues in `design.md`. They are not written as requirements.
- No application code, API contract, or database change. Nothing is implemented by this change.

## Capabilities

### New Capabilities
- `categories`: Describes the per-account categories used to label expenses, as implemented today.

### Modified Capabilities
<!-- None: this is a baseline. -->

## Impact

- Documentation only: adds `openspec/specs/categories/spec.md` once archived.
- Code the spec describes, unchanged: `CategoryController`, `CategoryService`, `CategoryRepository`, the category entity, its DTOs, migration V1.
