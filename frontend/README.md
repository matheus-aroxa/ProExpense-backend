# ProExpense frontend

Angular web app for ProExpense, built from the Claude Design prototype. One responsive app: desktop layouts with a sidebar, phone layouts with a floating tab bar.

## Running

```bash
npm install
npm start          # http://localhost:4200
npm run build      # dist/proexpense/browser
```

The backend doesn't enable CORS, so the app always calls `/api` on its own origin. The `API_URL` environment variable says which backend receives those calls, without the `/api` suffix:

- **Development:** `proxy.conf.mjs` reads `API_URL` from the shell or from the repository's `.env`, and defaults to `http://localhost:8090`. Restart `npm start` after changing it.
- **Vercel:** set `API_URL` in the project's environment variables, without a trailing slash (for example `https://proexpense-backend.onrender.com`). `vercel.mjs` declares a route that forwards `/api/*` to `${API_URL}/api/*`, serves static files as they are, and sends every other path to `index.html`. Vercel substitutes the variable at deploy time, so the file itself does not read `API_URL`.

Tailwind is available in templates. Preflight is left out (`src/tailwind.css`), and the global classes in `src/styles.scss` take precedence over utilities on the same element.

## What is wired to the backend

| Area | Endpoints used |
|---|---|
| Sign in, create account, sign out, token refresh | `/auth/signin`, `/auth/signup`, `/auth/logout`, `/auth/refresh` |
| Accounts | list by user, create, add member by email, active members, deactivate member |
| Cards | list, create, edit (name, accepts, limit, active) |
| Categories | list, create, edit (name, active) |
| Expenses | list, get, create (with monthly installments on credit), edit, delete |

The token subject is the email, so the signed in user is found in `/users` by email. `/expenses` returns every expense, so the app keeps only the ones of the account in use.

## Not ready yet

Anything the backend doesn't support opens the "feature that isn't ready yet" popup: income, invoices and payments, statement and balance, reports and budgets, AI insights, export, repeat expenses, closing and due days, member roles, rename, delete or leave an account, profile, photo, password, notifications, delete user and password reset.

## Structure

```
src/app/
  core/       API client, session, auth interceptor, account data, formatting
  shared/     icon, logo, tile, toast, not-ready popup
  layout/     shell: sidebar, account switcher, phone tab bar
  pages/      auth, dashboard, transactions (list and form), cards, categories, accounts, settings, more
```
