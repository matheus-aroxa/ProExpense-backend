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
});
