import { inject } from '@angular/core';
import { CanActivateFn, Router, Routes } from '@angular/router';
import { PendingVerification } from './core/pending-verification.service';
import { Session } from './core/session.service';

const signedIn: CanActivateFn = () => inject(Session).signedIn() || inject(Router).parseUrl('/signin');
const signedOut: CanActivateFn = () => !inject(Session).signedIn() || inject(Router).parseUrl('/dashboard');
const awaitingCode: CanActivateFn = () => !!inject(PendingVerification).email() || inject(Router).parseUrl('/signin');

export const routes: Routes = [
  { path: 'signin', canActivate: [signedOut], data: { mode: 'signin' }, title: 'Sign in, ProExpense', loadComponent: () => import('./pages/auth/auth').then(m => m.Auth) },
  { path: 'signup', canActivate: [signedOut], data: { mode: 'signup' }, title: 'Create your account, ProExpense', loadComponent: () => import('./pages/auth/auth').then(m => m.Auth) },
  { path: 'forgot-password', canActivate: [signedOut], title: 'Reset your password, ProExpense', loadComponent: () => import('./pages/forgot-password/forgot-password').then(m => m.ForgotPassword) },
  { path: 'verify-email', canActivate: [signedOut, awaitingCode], title: 'Verify your email, ProExpense', loadComponent: () => import('./pages/verify-email/verify-email').then(m => m.VerifyEmail) },
  {
    path: '', canActivate: [signedIn], loadComponent: () => import('./layout/shell').then(m => m.Shell),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      { path: 'dashboard', title: 'Dashboard, ProExpense', loadComponent: () => import('./pages/dashboard/dashboard').then(m => m.Dashboard) },
      { path: 'transactions', title: 'Transactions, ProExpense', loadComponent: () => import('./pages/transactions/transactions').then(m => m.Transactions) },
      { path: 'transactions/new', title: 'New expense, ProExpense', loadComponent: () => import('./pages/transactions/expense-form').then(m => m.ExpenseForm) },
      { path: 'transactions/:id/edit', title: 'Edit expense, ProExpense', loadComponent: () => import('./pages/transactions/expense-form').then(m => m.ExpenseForm) },
      { path: 'cards', title: 'Cards, ProExpense', loadComponent: () => import('./pages/cards/cards').then(m => m.Cards) },
      { path: 'categories', title: 'Categories, ProExpense', loadComponent: () => import('./pages/categories/categories').then(m => m.Categories) },
      { path: 'accounts', title: 'Account and members, ProExpense', loadComponent: () => import('./pages/accounts/accounts').then(m => m.Accounts) },
      { path: 'settings', title: 'Settings, ProExpense', loadComponent: () => import('./pages/settings/settings').then(m => m.Settings) },
      { path: 'more', title: 'More, ProExpense', loadComponent: () => import('./pages/more/more').then(m => m.More) },
    ],
  },
  { path: '**', redirectTo: '' },
];
