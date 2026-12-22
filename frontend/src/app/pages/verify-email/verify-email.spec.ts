import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { Api } from '../../core/api.service';
import { PendingVerification } from '../../core/pending-verification.service';
import { Session } from '../../core/session.service';
import { routes } from '../../app.routes';
import { VerifyEmail } from './verify-email';

describe('VerifyEmail', () => {
  const tokens = { token: 't', type: 'Bearer', refreshToken: 'r' };
  const auth = { verifyEmail: vi.fn(), resendVerification: vi.fn() };
  const session = { accept: vi.fn(), clear: vi.fn(), signedIn: () => false };

  beforeEach(() => {
    vi.useFakeTimers();
    vi.resetAllMocks();
    TestBed.configureTestingModule({
      providers: [provideRouter(routes), { provide: Api, useValue: { auth } }, { provide: Session, useValue: session }],
    });
  });

  afterEach(() => vi.useRealTimers());

  function create() {
    TestBed.inject(PendingVerification).email.set('jane@example.com');
    const fixture = TestBed.createComponent(VerifyEmail);
    fixture.detectChanges();
    return fixture;
  }

  it('shows the address the code went to', () => {
    expect(create().nativeElement.textContent).toContain('jane@example.com');
  });

  it('signs in and opens the dashboard when the code is accepted', async () => {
    auth.verifyEmail.mockResolvedValue(tokens);
    const fixture = create();
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);

    fixture.componentInstance.code.set('123456');
    await fixture.componentInstance.submit();

    expect(auth.verifyEmail).toHaveBeenCalledWith('jane@example.com', '123456');
    expect(session.accept).toHaveBeenCalledWith(tokens, 'jane@example.com');
    expect(navigate).toHaveBeenCalledWith('/dashboard');
  });

  it('shows the server message for a wrong code and stays signed out', async () => {
    auth.verifyEmail.mockRejectedValue(new HttpErrorResponse({ status: 400, error: { detail: 'Invalid or expired verification code' } }));
    const fixture = create();

    fixture.componentInstance.code.set('000000');
    await fixture.componentInstance.submit();
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('That code isn’t right');
    expect(fixture.nativeElement.querySelectorAll('.box.err').length).toBe(6);
    expect(fixture.componentInstance.code()).toBe('');
    expect(fixture.nativeElement.querySelector('input').value).toBe('');
    expect(fixture.nativeElement.querySelectorAll('.digit').length).toBe(0);
    expect(session.accept).not.toHaveBeenCalled();
  });

  it('keeps digits only and waits for all six', async () => {
    const fixture = create();
    const input = fixture.nativeElement.querySelector('input') as HTMLInputElement;

    input.value = '12ab 34';
    input.dispatchEvent(new Event('input'));
    fixture.detectChanges();
    await fixture.componentInstance.submit();

    expect(input.value).toBe('1234');
    expect(fixture.nativeElement.querySelector('button[type=submit]').disabled).toBe(true);

    expect(auth.verifyEmail).not.toHaveBeenCalled();
  });

  it('disables resend for 60 seconds after asking', async () => {
    auth.resendVerification.mockResolvedValue(undefined);
    const fixture = create();
    const button = () => fixture.nativeElement.querySelector('button.resend') as HTMLButtonElement;
    vi.advanceTimersByTime(60_000);
    fixture.detectChanges();
    expect(button().disabled).toBe(false);

    button().click();
    await Promise.resolve();
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('a new one is on its way');
    expect(auth.resendVerification).toHaveBeenCalledWith('jane@example.com');
    expect(button().disabled).toBe(true);
    expect(button().textContent).toContain('1:00');

    vi.advanceTimersByTime(59_000);
    fixture.detectChanges();
    expect(button().disabled).toBe(true);
    vi.advanceTimersByTime(1_000);
    fixture.detectChanges();
    expect(button().disabled).toBe(false);
  });

  it('redirects to sign-in when opened without a pending email', async () => {
    vi.useRealTimers();
    const router = TestBed.inject(Router);

    await router.navigateByUrl('/verify-email');

    expect(router.url).toBe('/signin');
  });
});
