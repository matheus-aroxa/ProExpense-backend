import { Service, signal } from '@angular/core';

/** The address waiting for its code. Memory only: reloading the page forgets it. */
@Service()
export class PendingVerification {
  readonly email = signal<string | null>(null);
}
