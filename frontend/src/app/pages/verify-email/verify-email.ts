import { Component, DestroyRef, ElementRef, afterNextRender, computed, inject, signal, viewChild } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { Api } from '../../core/api.service';
import { SignInResponse } from '../../core/api.types';
import { readError } from '../../core/errors';
import { PendingVerification } from '../../core/pending-verification.service';
import { Session } from '../../core/session.service';
import { AuthShell } from '../../shared/auth-shell';
import { Icon } from '../../shared/icon';
import { Logo } from '../../shared/logo';

const COOLDOWN_SECONDS = 60;

/** Asks for the emailed code. Nothing else of the app is reachable until it is accepted. */
@Component({
  selector: 'pe-verify-email',
  imports: [RouterLink, AuthShell, Logo, Icon],
  templateUrl: './verify-email.html',
  styleUrls: ['../auth/auth.scss', './verify-email.scss'],
})
export class VerifyEmail {
  private api = inject(Api);
  private session = inject(Session);
  private router = inject(Router);
  private pending = inject(PendingVerification);

  readonly email = this.pending.email() ?? '';
  readonly code = signal('');
  readonly boxes = computed(() => Array.from({ length: 6 }, (_, i) => this.code()[i] ?? ''));
  readonly active = computed(() => Math.min(this.code().length, 5));
  readonly busy = signal(false);
  readonly error = signal<string | null>(null);
  /** The last code was refused: the boxes stay red until it is edited. */
  readonly wrong = signal(false);
  readonly resent = signal(false);
  readonly cooldown = signal(0);
  readonly countdown = computed(() => `${Math.floor(this.cooldown() / 60)}:${String(this.cooldown() % 60).padStart(2, '0')}`);

  private field = viewChild.required<ElementRef<HTMLInputElement>>('field');
  private timer?: ReturnType<typeof setInterval>;

  constructor() {
    inject(DestroyRef).onDestroy(() => clearInterval(this.timer));
    // A code was just sent, and the server ignores another request for a minute
    this.startCooldown();
    afterNextRender(() => this.field().nativeElement.focus());
  }

  type(input: HTMLInputElement) {
    const digits = input.value.replace(/\D/g, '').slice(0, 6);
    // Written back even when unchanged, to drop a typed letter
    input.value = digits;
    this.code.set(digits);
    this.error.set(null);
    this.wrong.set(false);
  }

  private clearCode() {
    this.field().nativeElement.value = '';
    this.code.set('');
  }

  async submit() {
    const code = this.code();
    this.error.set(null);
    this.wrong.set(false);
    this.resent.set(false);
    if (code.length < 6) return;

    this.busy.set(true);
    let tokens: SignInResponse;
    try {
      tokens = await this.api.auth.verifyEmail(this.email, code);
    } catch (e) {
      const err = readError(e);
      this.wrong.set(err.status === 400);
      this.error.set(err.status === 400 ? 'That code isn’t right. Check the email and try again.' : err.message);
      this.clearCode();
      this.field().nativeElement.focus();
      this.busy.set(false);
      return;
    }

    try {
      await this.session.accept(tokens, this.email);
      this.pending.email.set(null);
      await this.router.navigateByUrl('/dashboard');
    } catch {
      // The email is verified by now, so a normal sign-in works
      this.session.clear();
    }
  }

  async resend() {
    if (this.cooldown()) return;
    this.error.set(null);
    this.wrong.set(false);
    this.resent.set(false);
    this.startCooldown();
    try {
      await this.api.auth.resendVerification(this.email);
      this.clearCode();
      this.resent.set(true);
      this.field().nativeElement.focus();
    } catch (e) {
      this.stopCooldown();
      this.error.set(readError(e).message);
    }
  }

  private startCooldown() {
    clearInterval(this.timer);
    this.cooldown.set(COOLDOWN_SECONDS);
    this.timer = setInterval(() => {
      this.cooldown.update(seconds => seconds - 1);
      if (!this.cooldown()) clearInterval(this.timer);
    }, 1000);
  }

  private stopCooldown() {
    clearInterval(this.timer);
    this.cooldown.set(0);
  }
}
