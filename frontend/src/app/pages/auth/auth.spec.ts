import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { Api } from '../../core/api.service';
import { PendingVerification } from '../../core/pending-verification.service';
import { Session } from '../../core/session.service';
import { Auth } from './auth';

describe('Auth', () => {
  const auth = { signUp: vi.fn(), resendVerification: vi.fn() };
  const session = { signIn: vi.fn() };
  let navigate: ReturnType<typeof vi.fn>;

  beforeEach(() => {
    vi.resetAllMocks();
    auth.resendVerification.mockResolvedValue(undefined);
    TestBed.configureTestingModule({
      providers: [provideRouter([]), { provide: Api, useValue: { auth } }, { provide: Session, useValue: session }],
    });
    navigate = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true) as unknown as ReturnType<typeof vi.fn>;
  });

  function create(mode: 'signin' | 'signup') {
    const fixture = TestBed.createComponent(Auth);
    fixture.componentRef.setInput('mode', mode);
    const component = fixture.componentInstance;
    component.name = 'Jane';
    component.email = 'Jane@Example.com';
    component.password = 'secret-123';
    component.confirm = 'secret-123';
    return component;
  }

  const pendingEmail = () => TestBed.inject(PendingVerification).email();

  it('goes to the code screen after sign-up, without signing in', async () => {
    auth.signUp.mockResolvedValue({ id: '1', name: 'Jane', email: 'jane@example.com' });

    await create('signup').submit();

    expect(pendingEmail()).toBe('jane@example.com');
    expect(navigate).toHaveBeenCalledWith('/verify-email');
    expect(session.signIn).not.toHaveBeenCalled();
    expect(auth.resendVerification).not.toHaveBeenCalled();
  });

  it('requests a new code and goes to the code screen on an unverified sign-in', async () => {
    session.signIn.mockRejectedValue(new HttpErrorResponse({ status: 403, error: { detail: 'Email not verified' } }));

    await create('signin').submit();

    expect(auth.resendVerification).toHaveBeenCalledWith('jane@example.com');
    expect(pendingEmail()).toBe('jane@example.com');
    expect(navigate).toHaveBeenCalledWith('/verify-email');
  });

  it('stays on sign-in when the password is wrong', async () => {
    session.signIn.mockRejectedValue(new HttpErrorResponse({ status: 401, error: { detail: 'Invalid email or password' } }));

    await create('signin').submit();

    expect(pendingEmail()).toBeNull();
    expect(navigate).not.toHaveBeenCalled();
  });

  it('sends no request when the confirmation differs', async () => {
    const component = create('signup');
    component.confirm = 'secret-124';

    await component.submit();

    expect(component.fields()['confirm']).toBe('The passwords don’t match.');
    expect(auth.signUp).not.toHaveBeenCalled();
  });

  it('asks to confirm the password when the confirmation is empty', async () => {
    const component = create('signup');
    component.confirm = '';

    await component.submit();

    expect(component.fields()['confirm']).toBe('Confirm your password.');
    expect(auth.signUp).not.toHaveBeenCalled();
  });

  it('shows the confirmation only on the second phase of sign up', () => {
    const fixture = TestBed.createComponent(Auth);
    fixture.componentRef.setInput('mode', 'signup');
    fixture.detectChanges();
    const count = () => fixture.nativeElement.querySelectorAll('input[name=confirm]').length;
    expect(count()).toBe(0);

    fixture.componentInstance.name = 'Ana';
    fixture.componentInstance.email = 'ana@example.com';
    fixture.componentInstance.next();
    fixture.detectChanges();
    expect(count()).toBe(1);
    expect(fixture.nativeElement.querySelectorAll('input[name=email]').length).toBe(0);
  });

  it('does not show the confirmation when signing in', () => {
    const fixture = TestBed.createComponent(Auth);
    fixture.componentRef.setInput('mode', 'signin');
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelectorAll('input[name=confirm]').length).toBe(0);
  });

  it('refuses a malformed email on phase 1', () => {
    const component = create('signup');
    component.email = 'not-an-email';
    component.next();
    expect(component.phase()).toBe(1);
    expect(component.fields()['email']).toBe('Email is invalid');

    component.email = 'ana@example.com';
    component.next();
    expect(component.phase()).toBe(2);
  });

  it('stays on phase 1 until name and email are filled', () => {
    const component = create('signup');
    component.name = '';
    component.next();
    expect(component.phase()).toBe(1);
    expect(component.fields()['name']).toBe('Enter your name.');

    component.name = 'Ana';
    component.next();
    expect(component.phase()).toBe(2);
  });

  it('links "Forgot password?" to the reset flow on sign-in', () => {
    const fixture = TestBed.createComponent(Auth);
    fixture.componentRef.setInput('mode', 'signin');
    fixture.detectChanges();

    const link = fixture.nativeElement.querySelector('a.forgot') as HTMLAnchorElement;
    expect(link.textContent).toContain('Forgot password?');
    expect(link.getAttribute('href')).toBe('/forgot-password');
  });
});
