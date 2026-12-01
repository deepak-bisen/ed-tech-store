import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

export interface CreatePaymentOrderResponse {
  paymentId: number;
  eduStoreOrderId: number;
  razorpayOrderId: string;
  amountPaise: number;
  currency: string;
  keyId: string;
  status: string;
}

export interface RazorpayCallbackResponse {
  razorpay_payment_id: string;
  razorpay_order_id: string;
  razorpay_signature: string;
}

export interface VerifyPaymentResponse {
  paymentId: number;
  eduStoreOrderId: number;
  razorpayPaymentId: string;
  status: string;
  orderStatus: string;
  captured: boolean;
}

@Injectable({ providedIn: 'root' })
export class PaymentService {
  private readonly http = inject(HttpClient);

  createPaymentOrder(orderId: number): Observable<CreatePaymentOrderResponse> {
    return this.http.post<CreatePaymentOrderResponse>('/api/v1/payments/create-order', { orderId });
  }

  verifyPayment(paymentId: number, callback: RazorpayCallbackResponse): Observable<VerifyPaymentResponse> {
    return this.http.post<VerifyPaymentResponse>('/api/v1/payments/verify', {
      paymentId,
      razorpayOrderId: callback.razorpay_order_id,
      razorpayPaymentId: callback.razorpay_payment_id,
      razorpaySignature: callback.razorpay_signature
    });
  }
}