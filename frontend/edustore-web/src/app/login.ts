import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from './auth.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, FormsModule, MatButtonModule, RouterLink],
  templateUrl: './login.html',
  styleUrl: './auth.scss'
})
export class LoginPage {
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  email = '';
  password = '';
  error = '';
  submitting = false;

  submit(): void {
    this.error = '';
    if (!this.email.trim() || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(this.email.trim()) || !this.password) {
      this.error = 'Enter a valid email address and password.';
      return;
    }

    this.submitting = true;
    this.authService.login({ email: this.email.trim(), password: this.password }).subscribe({
      next: response => {
        this.submitting = false;
        void this.router.navigate([response.role === 'ADMIN' ? '/admin/catalog' : '/library']);
      },
      error: (response: HttpErrorResponse) => {
        this.error = this.apiError(response, 'Login failed. Please try again.');
        this.submitting = false;
      }
    });
  }

  private apiError(response: HttpErrorResponse, fallback: string): string {
    return typeof response.error?.message === 'string' ? response.error.message : fallback;
  }
}