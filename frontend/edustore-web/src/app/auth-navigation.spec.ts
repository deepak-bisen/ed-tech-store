import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { vi } from 'vitest';
import { AuthService } from './auth.service';
import { HomePage } from './app';

describe('Storefront authentication navigation', () => {
  const authenticated = signal(false);
  const authService = {
    isAuthenticated: authenticated,
    logout: vi.fn(() => authenticated.set(false))
  };

  beforeEach(async () => {
    authenticated.set(false);
    vi.clearAllMocks();
    await TestBed.configureTestingModule({
      imports: [HomePage],
      providers: [provideRouter([]), { provide: AuthService, useValue: authService }]
    }).compileComponents();
  });

  it('shows login and signup when logged out, then logout when authenticated', () => {
    const fixture = TestBed.createComponent(HomePage);
    fixture.detectChanges();
    let content = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(content).toContain('Log in');
    expect(content).toContain('Get started');
    expect(content).not.toContain('Logged in');

    authenticated.set(true);
    fixture.detectChanges();
    content = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(content).toContain('Logged in');
    expect(content).toContain('Log out');
    expect(fixture.nativeElement.querySelector('a.signup-btn')).toBeNull();
  });

  it('logs out, resets navigation state, and returns to the storefront', () => {
    authenticated.set(true);
    const fixture = TestBed.createComponent(HomePage);
    fixture.detectChanges();
    const router = TestBed.inject(Router);
    const navigate = vi.spyOn(router, 'navigate').mockResolvedValue(true);

    (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('.nav-actions button')?.click();
    fixture.detectChanges();

    expect(authService.logout).toHaveBeenCalledOnce();
    expect(authenticated()).toBe(false);
    expect(navigate).toHaveBeenCalledWith(['/']);
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Get started');
  });
});