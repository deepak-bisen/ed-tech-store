import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

export const studentLibraryGuard: CanActivateFn = () => {
  const router = inject(Router);
  const token = localStorage.getItem('token');

  if (!token) {
    return router.createUrlTree(['/']);
  }

  try {
    const encodedPayload = token.split('.')[1];
    const payload = JSON.parse(atob(encodedPayload.replace(/-/g, '+').replace(/_/g, '/')));
    return payload.role === 'STUDENT' ? true : router.createUrlTree(['/']);
  } catch {
    return router.createUrlTree(['/']);
  }
};

export const adminGuard: CanActivateFn = () => {
  const router = inject(Router);
  const token = localStorage.getItem('token');

  if (!token) {
    return router.createUrlTree(['/']);
  }

  try {
    const encodedPayload = token.split('.')[1];
    const payload = JSON.parse(atob(encodedPayload.replace(/-/g, '+').replace(/_/g, '/')));
    return payload.role === 'ADMIN' ? true : router.createUrlTree(['/']);
  } catch {
    return router.createUrlTree(['/']);
  }
};