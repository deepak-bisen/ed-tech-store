import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { AuthResponse, AuthService } from './auth.service';

describe('AuthService', () => {
  let service: AuthService;
  let httpTestingController: HttpTestingController;

  const response: AuthResponse = {
    userId: 7,
    fullName: 'Student Example',
    email: 'student@example.test',
    role: 'STUDENT',
    token: 'signed-test-token',
    tokenType: 'Bearer'
  };

  beforeEach(() => {
    localStorage.removeItem('token');
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(AuthService);
    httpTestingController = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpTestingController.verify();
    localStorage.removeItem('token');
  });

  it('logs in and persists the returned token for existing guards and interceptors', () => {
    service.login({ email: 'student@example.test', password: 'student-password' }).subscribe();

    const request = httpTestingController.expectOne('/api/v1/auth/login');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({ email: 'student@example.test', password: 'student-password' });
    request.flush(response);

    expect(localStorage.getItem('token')).toBe('signed-test-token');
    expect(service.isAuthenticated()).toBe(true);
  });

  it('does not create a session when login fails', () => {
    let errorMessage = '';
    service.login({ email: 'student@example.test', password: 'wrong-password' }).subscribe({
      error: error => errorMessage = error.error.message
    });

    httpTestingController.expectOne('/api/v1/auth/login').flush(
      { message: 'Invalid email or password' },
      { status: 401, statusText: 'Unauthorized' }
    );

    expect(errorMessage).toBe('Invalid email or password');
    expect(localStorage.getItem('token')).toBeNull();
    expect(service.isAuthenticated()).toBe(false);
  });

  it('registers a student using only the backend DTO fields and starts the returned session', () => {
    service.register({
      fullName: 'Student Example',
      email: 'student@example.test',
      password: 'student-password'
    }).subscribe();

    const request = httpTestingController.expectOne('/api/v1/auth/register');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({
      fullName: 'Student Example',
      email: 'student@example.test',
      password: 'student-password'
    });
    expect(request.request.body.role).toBeUndefined();
    request.flush(response);

    expect(localStorage.getItem('token')).toBe('signed-test-token');
    expect(service.isAuthenticated()).toBe(true);
  });

  it('clears the token and authentication state on logout', () => {
    service.login({ email: 'student@example.test', password: 'student-password' }).subscribe();
    httpTestingController.expectOne('/api/v1/auth/login').flush(response);

    service.logout();

    expect(localStorage.getItem('token')).toBeNull();
    expect(service.isAuthenticated()).toBe(false);
  });
});