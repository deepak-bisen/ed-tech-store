import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { of, throwError } from 'rxjs';
import { vi } from 'vitest';
import { AuthService } from './auth.service';
import { LoginPage } from './login';
import { SignupPage } from './signup';

describe('Authentication pages', () => {
  const authService = {
    login: vi.fn(),
    register: vi.fn()
  };

  beforeEach(async () => {
    vi.clearAllMocks();
    authService.login.mockReturnValue(of({ role: 'STUDENT' }));
    authService.register.mockReturnValue(of({ role: 'STUDENT' }));
    await TestBed.configureTestingModule({
      imports: [LoginPage, SignupPage],
      providers: [provideRouter([]), { provide: AuthService, useValue: authService }]
    }).compileComponents();
  });

  it('shows the backend login error message', () => {
    authService.login.mockReturnValue(throwError(() => ({
      error: { message: 'Invalid email or password' }
    })));
    const fixture = TestBed.createComponent(LoginPage);
    fixture.componentInstance.email = 'student@example.test';
    fixture.componentInstance.password = 'wrong-password';

    fixture.componentInstance.submit();
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).querySelector('[role="alert"]')?.textContent)
      .toContain('Invalid email or password');
  });

  it('navigates to the student library after a successful login', () => {
    const fixture = TestBed.createComponent(LoginPage);
    const router = TestBed.inject(Router);
    const navigate = vi.spyOn(router, 'navigate').mockResolvedValue(true);
    fixture.componentInstance.email = ' student@example.test ';
    fixture.componentInstance.password = 'student-password';

    fixture.componentInstance.submit();

    expect(authService.login).toHaveBeenCalledWith({ email: 'student@example.test', password: 'student-password' });
    expect(navigate).toHaveBeenCalledWith(['/library']);
  });

  it('submits the signup fields and navigates to the library without a role selector', () => {
    const fixture = TestBed.createComponent(SignupPage);
    const router = TestBed.inject(Router);
    const navigate = vi.spyOn(router, 'navigate').mockResolvedValue(true);
    fixture.componentInstance.fullName = ' Student Example ';
    fixture.componentInstance.email = ' student@example.test ';
    fixture.componentInstance.password = 'student-password';

    fixture.componentInstance.submit();
    fixture.detectChanges();

    expect(authService.register).toHaveBeenCalledWith({
      fullName: 'Student Example', email: 'student@example.test', password: 'student-password'
    });
    expect(navigate).toHaveBeenCalledWith(['/library']);
    expect((fixture.nativeElement as HTMLElement).querySelector('select[name="role"]')).toBeNull();
  });
});