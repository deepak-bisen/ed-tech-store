import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

export type AdminOrderStatus = 'CREATED' | 'PENDING_PAYMENT' | 'PAID' | 'FAILED' | 'CANCELLED';
export type AdminPaymentStatus = 'CREATED' | 'PENDING' | 'AUTHORIZED' | 'CAPTURED' | 'SUCCESS' | 'FAILED' | 'REFUNDED';

export interface AdminOrder {
  orderId: number;
  customerEmail: string;
  orderDate: string;
  totalPaise: number;
  orderStatus: AdminOrderStatus;
  paymentStatus: AdminPaymentStatus | null;
  paymentProvider: string | null;
}

export interface AdminOrderFilters {
  from?: string;
  to?: string;
  orderStatus?: AdminOrderStatus | '';
  paymentStatus?: AdminPaymentStatus | '';
}

@Injectable({ providedIn: 'root' })
export class AdminOrdersService {
  private readonly http = inject(HttpClient);

  getOrders(filters: AdminOrderFilters = {}): Observable<AdminOrder[]> {
    let params = new HttpParams();
    if (filters.from) params = params.set('from', filters.from);
    if (filters.to) params = params.set('to', filters.to);
    if (filters.orderStatus) params = params.set('orderStatus', filters.orderStatus);
    if (filters.paymentStatus) params = params.set('paymentStatus', filters.paymentStatus);
    return this.http.get<AdminOrder[]>('/api/v1/admin/orders', { params });
  }
}