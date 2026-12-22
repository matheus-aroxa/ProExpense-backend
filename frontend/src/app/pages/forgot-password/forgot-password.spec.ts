import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Api } from '../../core/api.service';
import { routes } from '../../app.routes';
import { ForgotPassword } from './forgot-password';

describe('ForgotPassword', () => {
  const auth = { forgotPassword: vi.fn(), verifyResetCode: vi.fn(), resetPassword: vi.fn() };
  const wrongCode = () => new HttpErrorResponse({ status: 400, error: { detail: 'Invalid or expired reset code' } });

  beforeEach(() => {
    vi.useFakeTimers();
    vi.resetAllMocks();
    auth.forgotPassword.mockResolvedValue(undefined);
    auth.verifyResetCode.mockResolvedValue(undefined);
    auth.resetPassword.mockResolvedValue(undefined);
    TestBed.configureTestingModule({ providers: [provideRouter(routes), { provide: Api, useValue: { auth } }] });
  });

  afterEach(() => vi.useRealTimers());

  const text = (fixture: { nativeElement: HTMLElement }) => fixture.nativeElement.textContent ?? '';

  function create() {
    const fixture = TestBed.createComponent(ForgotPassword);
    fixture.detectChanges();
    return fixture;
  }

  async function toCodeStep() {
    const fixture = create();
    fixture.componentInstance.email = ' Jane@Example.com ';
    await fixture.componentInstance.sendCode();
    fixture.detectChanges();
    return fixture;
  }

  async function toPasswordStep() {
    const fixture = await toCodeStep();
    fixture.componentInstance.code.set('482917');
    await fixture.componentInstance.checkCode();
    fixture.detectChanges();
    return fixture;
  }

  it('starts on the email step, which is also where a reload lands', () => {
    const fixture = create();

    expect(fixture.componentInstance.step()).toBe('email');
    expect(text(fixture)).toContain('Reset your password');
    expect(fixture.nativeElement.querySelector('a[href="/signin"]').textContent).toContain('Back to sign in');
  });

  it('refuses an email that is not well-formed without sending anything', async () => {
    const fixture = create();
    fixture.componentInstance.email = 'matheus@example';

    await fixture.componentInstance.sendCode();
    fixture.detectChanges();

    expect(text(fixture)).toContain('Email is invalid');
    expect(auth.forgotPassword).not.toHaveBeenCalled();
    expect(fixture.componentInstance.step()).toBe('email');
  });

  it('asks for the code after the email is sent', async () => {
    const fixture = await toCodeStep();

    expect(auth.forgotPassword).toHaveBeenCalledWith('Jane@Example.com');
    expect(fixture.componentInstance.step()).toBe('code');
    expect(text(fixture)).toContain('If jane@example.com has an account, a 6-digit code to reset the password is on its way.');
  });

  it('marks the digits and stays on the code step when the code is refused', async () => {
    auth.verifyResetCode.mockRejectedValue(wrongCode());
    const fixture = await toCodeStep();

    fixture.componentInstance.code.set('000000');
    await fixture.componentInstance.checkCode();
    fixture.detectChanges();

    expect(text(fixture)).toContain('That code isn’t right. Check the email and try again.');
    expect(fixture.nativeElement.querySelectorAll('.box.err').length).toBe(6);
    expect(fixture.componentInstance.code()).toBe('');
    expect(fixture.componentInstance.step()).toBe('code');
  });

  it('keeps digits only and waits for all six', async () => {
    const fixture = await toCodeStep();
    const input = fixture.nativeElement.querySelector('input') as HTMLInputElement;

    input.value = '12ab 34';
    input.dispatchEvent(new Event('input'));
    fixture.detectChanges();
    await fixture.componentInstance.checkCode();

    expect(input.value).toBe('1234');
    expect(fixture.nativeElement.querySelector('button[type=submit]').disabled).toBe(true);
    expect(auth.verifyResetCode).not.toHaveBeenCalled();
  });

  it('moves to the new password step when the code is right', async () => {
    const fixture = await toPasswordStep();

    expect(auth.verifyResetCode).toHaveBeenCalledWith('jane@example.com', '482917');
    expect(text(fixture)).toContain('Choose a new password');
    expect(text(fixture)).toContain('This is the new password for jane@example.com.');
  });

  it('resends the code, says the old one is dead and waits 60 seconds', async () => {
    const fixture = await toCodeStep();
    expect(fixture.componentInstance.cooldown()).toBe(60);

    vi.advanceTimersByTime(60_000);
    fixture.detectChanges();
    await fixture.componentInstance.resend();
    fixture.detectChanges();

    expect(auth.forgotPassword).toHaveBeenLastCalledWith('jane@example.com');
    expect(text(fixture)).toContain('We sent a new code. The old one no longer works.');
    expect(fixture.componentInstance.cooldown()).toBe(60);
    expect(fixture.nativeElement.querySelector('.resend').disabled).toBe(true);
    expect(text(fixture)).toContain('Resend in 1:00');
  });

  it('goes back to the email step to use another email', async () => {
    const fixture = await toCodeStep();

    fixture.nativeElement.querySelector('.other button').click();
    fixture.detectChanges();

    expect(fixture.componentInstance.step()).toBe('email');
    expect(text(fixture)).toContain('Reset your password');
  });

  it('refuses a weak password without sending anything', async () => {
    const fixture = await toPasswordStep();
    fixture.componentInstance.password = 'short';
    fixture.componentInstance.confirm = 'short';

    await fixture.componentInstance.savePassword();
    fixture.detectChanges();

    expect(text(fixture)).toContain('Your password doesn’t meet the requirements.');
    expect(auth.resetPassword).not.toHaveBeenCalled();
  });

  it('refuses a confirmation that differs without sending anything', async () => {
    const fixture = await toPasswordStep();
    fixture.componentInstance.password = 'secret-123!';
    fixture.componentInstance.confirm = 'secret-124!';

    await fixture.componentInstance.savePassword();
    fixture.detectChanges();

    expect(text(fixture)).toContain('The passwords don’t match.');
    expect(auth.resetPassword).not.toHaveBeenCalled();
  });

  it('confirms the change and offers sign-in', async () => {
    const fixture = await toPasswordStep();
    fixture.componentInstance.password = 'secret-123!';
    fixture.componentInstance.confirm = 'secret-123!';

    await fixture.componentInstance.savePassword();
    fixture.detectChanges();

    expect(auth.resetPassword).toHaveBeenCalledWith('jane@example.com', '482917', 'secret-123!');
    expect(text(fixture)).toContain('Password changed');
    expect(fixture.nativeElement.querySelector('a[href="/signin"]').textContent).toContain('Sign in');
  });

  it('goes back to the code step when the code is no longer valid at the end', async () => {
    auth.resetPassword.mockRejectedValue(wrongCode());
    const fixture = await toPasswordStep();
    fixture.componentInstance.password = 'secret-123!';
    fixture.componentInstance.confirm = 'secret-123!';

    await fixture.componentInstance.savePassword();
    fixture.detectChanges();

    expect(fixture.componentInstance.step()).toBe('code');
    expect(text(fixture)).toContain('That code isn’t right. Check the email and try again.');
  });

  it('shows the server message for a password it refuses', async () => {
    auth.resetPassword.mockRejectedValue(new HttpErrorResponse({ status: 400, error: { detail: 'x', errors: { newPassword: ['Password must contain letters, numbers and special characters'] } } }));
    const fixture = await toPasswordStep();
    fixture.componentInstance.password = 'secret-123!';
    fixture.componentInstance.confirm = 'secret-123!';

    await fixture.componentInstance.savePassword();
    fixture.detectChanges();

    expect(fixture.componentInstance.step()).toBe('password');
    expect(fixture.componentInstance.fields()['password']).toBe('Password must contain letters, numbers and special characters');
  });
});
