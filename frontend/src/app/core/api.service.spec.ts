import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Api } from './api.service';

describe('Api password reset', () => {
  let api: Api;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    api = TestBed.inject(Api);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('asks for a code', async () => {
    const done = api.auth.forgotPassword('jane@example.com');
    const req = http.expectOne(r => r.url.endsWith('/api/v1/auth/forgot-password'));
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ email: 'jane@example.com' });
    req.flush(null, { status: 204, statusText: 'No Content' });
    await done;
  });

  it('checks a code', async () => {
    const done = api.auth.verifyResetCode('jane@example.com', '123456');
    const req = http.expectOne(r => r.url.endsWith('/api/v1/auth/verify-reset-code'));
    expect(req.request.body).toEqual({ email: 'jane@example.com', code: '123456' });
    req.flush(null, { status: 204, statusText: 'No Content' });
    await done;
  });

  it('resets the password', async () => {
    const done = api.auth.resetPassword('jane@example.com', '123456', 'new-pass-1!');
    const req = http.expectOne(r => r.url.endsWith('/api/v1/auth/reset-password'));
    expect(req.request.body).toEqual({ email: 'jane@example.com', code: '123456', newPassword: 'new-pass-1!' });
    req.flush(null, { status: 204, statusText: 'No Content' });
    await done;
  });
});
