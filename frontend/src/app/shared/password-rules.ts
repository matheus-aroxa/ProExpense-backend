import { Component, computed, effect, input, signal } from '@angular/core';
import { Icon } from './icon';

/** Live checklist of what a new password needs. Mirrors the server's StrongPassword rules. */
@Component({
  selector: 'pe-password-rules',
  imports: [Icon],
  template: `
    <ul class="rules" [class.off]="!started()" [attr.aria-hidden]="!started() ? true : null" aria-label="Password requirements">
      @for (rule of rules(); track rule.label) {
        <li [class.met]="rule.met">
          <span class="mark"><pe-icon [name]="rule.met ? 'check' : 'x'" [size]="11" [stroke]="2.6" /></span>
          {{ rule.label }}<span class="sr"> — {{ rule.met ? 'met' : 'not met' }}</span>
        </li>
      }
    </ul>
  `,
  styles: `
    .rules { list-style: none; margin: 0; padding: 0; display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 8px 12px; }
    .rules.off { display: none; }
    li { display: flex; align-items: center; gap: 10px; font-size: 13px; color: var(--muted); }
    li.met { color: var(--text); }
    .mark { width: 18px; height: 18px; border-radius: 50%; display: inline-flex; align-items: center; justify-content: center;
      background: #3a1a1a; color: #ff6b6b; flex: none; }
    li.met .mark { background: #6fcf97; color: #0b1f12; }
    .sr { position: absolute; width: 1px; height: 1px; overflow: hidden; clip-path: inset(50%); white-space: nowrap; }
  `,
})
export class PasswordRules {
  readonly value = input('');
  /** Stays true once the user has typed, even if the field is cleared again. */
  readonly started = signal(false);
  constructor() {
    effect(() => { if (this.value()) this.started.set(true); });
  }
  readonly rules = computed(() => {
    const v = this.value();
    return [
      { label: 'At least 8 characters', met: v.length >= 8 },
      { label: 'At least 1 letter', met: /[A-Za-z]/.test(v) },
      { label: 'At least 1 number', met: /\d/.test(v) },
      { label: 'At least 1 symbol', met: /[^A-Za-z\d\s]/.test(v) },
    ];
  });
}
