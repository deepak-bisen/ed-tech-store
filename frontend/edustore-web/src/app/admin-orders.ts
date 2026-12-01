import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { RouterLink } from '@angular/router';
import { AdminOrder, AdminOrderFilters, AdminOrderStatus, AdminOrdersService, AdminPaymentStatus } from './admin-orders.service';

@Component({
  selector: 'app-admin-orders',
  standalone: true,
  imports: [CommonModule, FormsModule, MatButtonModule, MatProgressSpinnerModule, RouterLink],
  templateUrl: './admin-orders.html',
  styleUrl: './admin-orders.scss'
})
export class AdminOrdersPage implements OnInit {
  private readonly ordersService = inject(AdminOrdersService);

  readonly orderStatuses: AdminOrderStatus[] = ['CREATED', 'PENDING_PAYMENT', 'PAID', 'FAILED', 'CANCELLED'];
  readonly paymentStatuses: AdminPaymentStatus[] = ['CREATED', 'PENDING', 'AUTHORIZED', 'CAPTURED', 'SUCCESS', 'FAILED', 'REFUNDED'];
  filters: AdminOrderFilters = { from: '', to: '', orderStatus: '', paymentStatus: '' };
  orders: AdminOrder[] = [];
  loading = true;
  error = '';
  private requestPending = false;

  ngOnInit(): void {
    this.loadOrders();
  }

  loadOrders(): void {
    if (this.requestPending) {
      return;
    }
    if (this.filters.from && this.filters.to && this.filters.from > this.filters.to) {
      this.error = 'From date must not be after to date.';
      this.orders = [];
      this.loading = false;
      return;
    }

    const requestFilters: AdminOrderFilters = { ...this.filters };
    this.requestPending = true;
    this.loading = true;
    this.error = '';
    this.ordersService.getOrders(requestFilters).subscribe({
      next: orders => {
        this.orders = orders;
        this.loading = false;
        this.requestPending = false;
      },
      error: (response: HttpErrorResponse) => {
        this.error = response.status === 403 ? 'You do not have permission to view orders.' : 'Orders could not be loaded. Please try again.';
        this.loading = false;
        this.requestPending = false;
      }
    });
  }

  clearFilters(): void {
    if (this.requestPending) {
      return;
    }
    this.filters = { from: '', to: '', orderStatus: '', paymentStatus: '' };
    this.loadOrders();
  }
}