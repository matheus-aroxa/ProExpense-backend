import { Component, OnInit, Service, computed, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Logo } from './logo';

/** Whether the phone sheet has been opened, so moving between auth screens doesn't lower it again. */
@Service()
export class Sheet {
  readonly opened = signal(false);
}

/** Frame of the signed-out screens: brand art beside the content, or above a bottom sheet on phones. */
@Component({
  selector: 'pe-auth-shell',
  imports: [RouterLink, Logo],
  templateUrl: './auth-shell.html',
  styleUrl: './auth-shell.scss',
})
export class AuthShell implements OnInit {
  private sheet = inject(Sheet);

  /** Phones start on a lowered sheet with the two choices (sign-in only). */
  readonly welcomeable = input(false);
  readonly welcome = computed(() => this.welcomeable() && !this.sheet.opened());
  readonly focused = signal(false);
  readonly typing = computed(() => this.welcomeable() && this.focused());
  readonly drag = signal(0);

  private startY: number | null = null;

  ngOnInit() {
    if (!this.welcomeable()) this.sheet.opened.set(true);
  }

  open() {
    this.sheet.opened.set(true);
  }

  focusIn(event: FocusEvent) {
    if (event.target instanceof HTMLInputElement) this.focused.set(true);
  }

  down(event: PointerEvent) {
    this.startY = event.clientY;
    (event.currentTarget as HTMLElement).setPointerCapture?.(event.pointerId);
  }

  move(event: PointerEvent) {
    if (this.startY !== null) this.drag.set(event.clientY - this.startY);
  }

  up() {
    if (this.startY === null) return;
    const distance = this.drag();
    this.startY = null;
    this.drag.set(0);
    const tap = Math.abs(distance) < 6;
    if (this.welcome()) {
      if (tap || distance < -40) this.open();
    } else if (tap || distance > 40) {
      this.lower();
    }
  }

  /** Keyboard activation; pointer taps are handled by up(). */
  press(event: MouseEvent) {
    if (event.detail === 0) this.welcome() ? this.open() : this.lower();
  }

  private lower() {
    if (this.typing()) {
      (document.activeElement as HTMLElement | null)?.blur();
      this.focused.set(false);
    } else {
      this.sheet.opened.set(false);
    }
  }
}
