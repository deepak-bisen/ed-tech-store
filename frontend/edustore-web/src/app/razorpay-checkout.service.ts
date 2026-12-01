import { DOCUMENT } from '@angular/common';
import { Injectable, inject } from '@angular/core';

export interface RazorpayCheckoutResponse {
  razorpay_payment_id: string;
  razorpay_order_id: string;
  razorpay_signature: string;
}

export interface RazorpayCheckoutOptions {
  key: string;
  amount: number;
  currency: string;
  name: string;
  description: string;
  order_id: string;
  handler: (response: RazorpayCheckoutResponse) => void;
  modal: { ondismiss: () => void };
}

export interface RazorpayFailure {
  error?: { description?: string };
}

interface RazorpayCheckoutInstance {
  open(): void;
  on(event: 'payment.failed', handler: (failure: RazorpayFailure) => void): void;
}

interface RazorpayCheckoutConstructor {
  new(options: RazorpayCheckoutOptions): RazorpayCheckoutInstance;
}

type RazorpayWindow = Window & { Razorpay?: RazorpayCheckoutConstructor };

@Injectable({ providedIn: 'root' })
export class RazorpayCheckoutService {
  private readonly document = inject(DOCUMENT);
  private sdkPromise: Promise<RazorpayCheckoutConstructor> | null = null;

  launch(
    options: RazorpayCheckoutOptions,
    onFailure: (failure: RazorpayFailure) => void
  ): Promise<void> {
    return this.loadSdk().then(Razorpay => {
      const checkout = new Razorpay(options);
      checkout.on('payment.failed', onFailure);
      checkout.open();
    });
  }

  private loadSdk(): Promise<RazorpayCheckoutConstructor> {
    const browserWindow = this.document.defaultView as RazorpayWindow | null;
    if (!browserWindow) {
      return Promise.reject(new Error('Razorpay Checkout is unavailable in this browser.'));
    }
    if (browserWindow.Razorpay) {
      return Promise.resolve(browserWindow.Razorpay);
    }
    if (this.sdkPromise) {
      return this.sdkPromise;
    }

    this.sdkPromise = new Promise<RazorpayCheckoutConstructor>((resolve, reject) => {
      const script = this.document.createElement('script');
      script.src = 'https://checkout.razorpay.com/v1/checkout.js';
      script.async = true;
      script.dataset['razorpayCheckout'] = 'true';
      script.onload = () => {
        if (browserWindow.Razorpay) {
          resolve(browserWindow.Razorpay);
        } else {
          script.remove();
          reject(new Error('Razorpay Checkout could not be initialized.'));
        }
      };
      script.onerror = () => {
        script.remove();
        reject(new Error('Razorpay Checkout script could not be loaded.'));
      };
      this.document.head.appendChild(script);
    }).catch(error => {
      this.sdkPromise = null;
      throw error;
    });

    return this.sdkPromise;
  }
}