import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, provideRouter, RouterStateSnapshot, UrlTree } from '@angular/router';
import { adminGuard, studentLibraryGuard } from './auth.guard';

describe('Authentication route guards', () => {
  beforeEach(() => {
    localStorage.removeItem('token');
    TestBed.configureTestingModule({ providers: [provideRouter([])] });
  });

  afterEach(() => localStorage.removeItem('token'));

  it('redirects an unauthenticated visitor from student library routes', () => {
    const result = TestBed.runInInjectionContext(() =>
      studentLibraryGuard({} as ActivatedRouteSnapshot, {} as RouterStateSnapshot)
    );

    expect(result).toBeInstanceOf(UrlTree);
  });

  it('keeps admin routes restricted to an ADMIN token', () => {
    localStorage.setItem('token', tokenWithRole('STUDENT'));
    const studentResult = TestBed.runInInjectionContext(() =>
      adminGuard({} as ActivatedRouteSnapshot, {} as RouterStateSnapshot)
    );
    localStorage.setItem('token', tokenWithRole('ADMIN'));
    const adminResult = TestBed.runInInjectionContext(() =>
      adminGuard({} as ActivatedRouteSnapshot, {} as RouterStateSnapshot)
    );

    expect(studentResult).toBeInstanceOf(UrlTree);
    expect(adminResult).toBe(true);
  });
});

function tokenWithRole(role: 'STUDENT' | 'ADMIN'): string {
  return `header.${btoa(JSON.stringify({ role }))}.signature`;
}