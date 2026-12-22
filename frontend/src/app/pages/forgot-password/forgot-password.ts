import { Component, DestroyRef, ElementRef, Injector, afterNextRender, computed, inject, signal, viewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Api } from '../../core/api.service';
import { EMAIL, EMAIL_HINT } from '../../core/email';
import { readError } from '../../core/errors';
import { AuthShell } from '../../shared/auth-shell';
import { Icon } from '../../shared/icon';
import { Logo } from '../../shared/logo';
import { PasswordRules } from '../../shared/password-rules';

const COOLDOWN_SECONDS = 60;
const STRONG = /^(?=.*[A-Za-z])(?=.*\d)(?=.*[^A-Za-z\d\s]).*$/;

type Step = 'email' | 'code' | 'password' | 'done';

/** Reset a forgotten password: email, emailed code, new password. Everything is kept in memory, so a reload starts over. */
@Component({
  selector: 'pe-forgot-password',
  imports: [FormsModule, RouterLink, AuthShell, Logo, Icon, PasswordRules],
  templateUrl: './forgot-password.html',
  styleUrls: ['../auth/auth.scss', '../verify-email/verify-email.scss', './forgot-password.scss'],
})
export class ForgotPassword {
  private api = inject(Api);
  private injector = inject(Injector);

  readonly step = signal<Step>('email');
  readonly busy = signal(false);
  readonly error = signal<string | null>(null);
  readonly fields = signal<Record<string, string>>({});

  email = '';
  /** The address the code went to, as the server sees it. */
  readonly address = signal('');

  readonly code = signal('');
  readonly boxes = computed(() => Array.from({ length: 6 }, (_, i) => this.code()[i] ?? ''));
  readonly active = computed(() => Math.min(this.code().length, 5));
  /** The last code was refused: the boxes stay red until it is edited. */
  readonly wrong = signal(false);
  readonly resent = signal(false);
  readonly cooldown = signal(0);
  readonly countdown = computed(() => `${Math.floor(this.cooldown() / 60)}:${String(this.cooldown() % 60).padStart(2, '0')}`);

  password = '';
  confirm = '';

  private field = viewChild<ElementRef<HTMLInputElement>>('field');
  /** The code the server accepted, sent again with the new password. */
  private accepted = '';
  private timer?: ReturnType<typeof setInterval>;

  constructor() {
    inject(DestroyRef).onDestroy(() => clearInterval(this.timer));
  }

  async sendCode() {
    const email = this.email.trim();
    this.error.set(null);
    if (!EMAIL.test(email)) {
      this.fields.set({ email: EMAIL_HINT });
      return;
    }
    this.fields.set({});

    this.busy.set(true);
    try {
      await this.api.auth.forgotPassword(email);
    } catch (e) {
      this.fields.set(readError(e).fields);
      this.error.set(readError(e).message);
      return;
    } finally {
      this.busy.set(false);
    }

    this.address.set(email.toLowerCase());
    this.clearCode();
    this.resent.set(false);
    this.startCooldown();
    this.go('code');
  }

  type(input: HTMLInputElement) {
    const digits = input.value.replace(/\D/g, '').slice(0, 6);
    // Written back even when unchanged, to drop a typed letter
    input.value = digits;
    this.code.set(digits);
    this.error.set(null);
    this.wrong.set(false);
  }

  async checkCode() {
    const code = this.code();
    this.error.set(null);
    this.wrong.set(false);
    this.resent.set(false);
    if (code.length < 6) return;

    this.busy.set(true);
    try {
      await this.api.auth.verifyResetCode(this.address(), code);
    } catch (e) {
      const err = readError(e);
      this.wrong.set(err.status === 400);
      this.error.set(err.status === 400 ? 'That code isn’t right. Check the email and try again.' : err.message);
      this.clearCode();
      this.focusField();
      return;
    } finally {
      this.busy.set(false);
    }

    this.accepted = code;
    this.go('password');
  }

  async resend() {
    if (this.cooldown()) return;
    this.error.set(null);
    this.wrong.set(false);
    this.resent.set(false);
    this.startCooldown();
    try {
      await this.api.auth.forgotPassword(this.address());
      this.clearCode();
      this.resent.set(true);
      this.focusField();
    } catch (e) {
      this.stopCooldown();
      this.error.set(readError(e).message);
    }
  }

  useAnotherEmail() {
    this.stopCooldown();
    this.clearCode();
    this.error.set(null);
    this.wrong.set(false);
    this.resent.set(false);
    this.go('email');
  }

  async savePassword() {
    const f: Record<string, string> = {};
    if (this.password.length < 8 || this.password.length > 72 || !STRONG.test(this.password)) {
      f['password'] = 'Your password doesn’t meet the requirements.';
    }
    if (this.confirm !== this.password) f['confirm'] = 'The passwords don’t match.';
    this.fields.set(f);
    this.error.set(null);
    if (Object.keys(f).length) return;

    this.busy.set(true);
    try {
      await this.api.auth.resetPassword(this.address(), this.accepted, this.password);
    } catch (e) {
      const err = readError(e);
      if (err.status === 400 && err.fields['newPassword']) {
        this.fields.set({ password: err.fields['newPassword'] });
      } else if (err.status === 400) {
        // The code expired or was replaced in the meantime
        this.password = '';
        this.confirm = '';
        this.fields.set({});
        this.clearCode();
        this.wrong.set(true);
        this.error.set('That code isn’t right. Check the email and try again.');
        this.go('code');
      } else {
        this.error.set(err.message);
      }
      return;
    } finally {
      this.busy.set(false);
    }

    this.password = '';
    this.confirm = '';
    this.accepted = '';
    this.go('done');
  }

  private go(step: Step) {
    this.fields.update(f => (step === 'password' ? {} : f));
    this.step.set(step);
    this.focusField();
  }

  private clearCode() {
    const input = this.field()?.nativeElement;
    if (input) input.value = '';
    this.code.set('');
  }

  private focusField() {
    afterNextRender(() => this.field()?.nativeElement.focus(), { injector: this.injector });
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
