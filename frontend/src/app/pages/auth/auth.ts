import { ChangeDetectionStrategy, Component, computed, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { Api } from '../../core/api.service';
import { readError } from '../../core/errors';
import { PendingVerification } from '../../core/pending-verification.service';
import { Session } from '../../core/session.service';
import { AuthShell } from '../../shared/auth-shell';
import { Ui } from '../../core/ui.service';
import { Icon } from '../../shared/icon';
import { Logo } from '../../shared/logo';

/** Sign in and create an account (F-01, F-02). */
@Component({
  selector: 'pe-auth',
  imports: [FormsModule, RouterLink, AuthShell, Logo, Icon],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './auth.html',
  styleUrl: './auth.scss',
})
export class Auth {
  private api = inject(Api);
  private session = inject(Session);
  private router = inject(Router);
  private pending = inject(PendingVerification);
  readonly ui = inject(Ui);

  readonly mode = input<'signin' | 'signup'>('signin');
  readonly signup = computed(() => this.mode() === 'signup');

  name = '';
  email = '';
  password = '';
  readonly showPassword = signal(false);
  readonly busy = signal(false);
  readonly error = signal<string | null>(null);
  readonly fields = signal<Record<string, string>>({});
  /** The server refused the email and password pair, so both fields are marked. */
  readonly rejected = signal(false);

  async submit() {
    const f: Record<string, string> = {};
    if (this.signup() && !this.name.trim()) f['name'] = 'Enter your name.';
    if (!this.email.trim()) f['email'] = 'Enter your email.';
    if (!this.password) f['password'] = 'Enter your password.';
    this.fields.set(f);
    this.error.set(null);
    this.rejected.set(false);
    if (Object.keys(f).length) return;
    this.busy.set(true);
    try {
      if (this.signup()) {
        const user = await this.api.auth.signUp(this.name.trim(), this.email.trim(), this.password);
        await this.askForCode(user.email);
        return;
      }
      await this.session.signIn(this.email, this.password);
      this.router.navigateByUrl('/dashboard');
    } catch (e) {
      const err = readError(e);
      if (!this.signup() && err.status === 403 && err.message === 'Email not verified') {
        const email = this.email.trim().toLowerCase();
        // A failure here is not fatal: the code screen offers to resend
        this.api.auth.resendVerification(email).catch(() => undefined);
        await this.askForCode(email);
        return;
      }
      this.fields.set(err.fields);
      this.rejected.set(err.status === 401 && !this.signup());
      this.error.set(err.status === 401 && !this.signup()
        ? 'That email and password don’t match. Check both and try again, or reset your password.'
        : err.message);
    } finally {
      this.busy.set(false);
    }
  }

  private async askForCode(email: string) {
    this.pending.email.set(email);
    await this.router.navigateByUrl('/verify-email');
  }
}
