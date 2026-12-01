import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from './auth.service';

@Component({
  selector: 'app-signup',
  standalone: true,
  imports: [CommonModule, FormsModule, MatButtonModule, RouterLink],
  templateUrl: './signup.html',
  styleUrl: './auth.scss'
})
export class SignupPage {
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  fullName = '';
  email = '';
  password = '';
  error = '';
  submitting = false;

  submit(): void {
    this.error = '';
    if (this.fullName.trim().length < 2 || this.fullName.trim().length > 100) {
      this.error = 'Full name must be between 2 and 100 characters.';
      return;
    }
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(this.email.trim())) {
      this.error = 'Enter a valid email address.';
      return;
    }
    if (this.password.length < 8 || this.password.length > 72) {
      this.error = 'Password must be between 8 and 72 characters.';
      return;
    }

    this.submitting = true;
    this.authService.register({
      fullName: this.fullName.trim(),
      email: this.email.trim(),
      password: this.password
    }).subscribe({
      next: () => {
        this.submitting = false;
        void this.router.navigate(['/library']);
      },
      error: (response: HttpErrorResponse) => {
        this.error = this.apiError(response, 'Registration failed. Please try again.');
        this.submitting = false;
      }
    });
  }

  private apiError(response: HttpErrorResponse, fallback: string): string {
    return typeof response.error?.message === 'string' ? response.error.message : fallback;
  }
}