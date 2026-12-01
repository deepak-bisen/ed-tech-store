import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectorRef, Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from './auth.service';
import { CartService } from './cart.service';
import { CheckoutResponse, CheckoutService } from './checkout.service';
import { CreatePaymentOrderResponse, PaymentService } from './payment.service';
import { Product } from './product.model';
import { RazorpayCheckoutOptions, RazorpayCheckoutResponse, RazorpayCheckoutService, RazorpayFailure } from './razorpay-checkout.service';

@Component({
  selector: 'app-cart-page',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './cart.html',
  styleUrl: './cart.scss'
})
export class CartPage {
  private readonly cartService = inject(CartService);
  private readonly checkoutService = inject(CheckoutService);
  private readonly paymentService = inject(PaymentService);
  private readonly razorpayCheckout = inject(RazorpayCheckoutService);
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);
  private readonly changeDetector = inject(ChangeDetectorRef);

  couponInput = '';
  appliedCoupon = '';
  couponFeedback = '';
  cartFeedback = '';
  checkoutError = '';
  submitting = false;
  checkoutResult: CheckoutResponse | null = null;
  completedProducts: Product[] = [];
  paymentStatus: 'PENDING' | 'PROCESSING' | 'SUCCESS' | 'FAILED' = 'PENDING';
  paymentInProgress = false;
  paymentMessage = '';

  get products(): Product[] {
    return this.cartService.items;
  }

  get estimatedSubtotalPaise(): number {
    return this.products.reduce((sum, product) => sum + product.pricePaise, 0);
  }

  get upgradeCreditPaise(): number | null {
    return this.responseAmount(/Upgrade credit:\s*(\d+)\s*paise/i);
  }

  get couponDiscountPaise(): number | null {
    return this.responseAmount(/coupon discount:\s*(\d+)\s*paise/i);
  }

  get taxableBasePaise(): number | null {
    return this.checkoutResult ? this.checkoutResult.totalPaise - this.checkoutResult.gstPaise : null;
  }

  get isAuthenticated(): boolean {
    return this.authService.isAuthenticated();
  }

  productTypeLabel(product: Product): string {
    return product.productType.replaceAll('_', ' ').toLowerCase();
  }

  formatPrice(paise: number): string {
    return new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' }).format(paise / 100);
  }

  applyCoupon(): void {
    const code = this.couponInput.trim();
    if (!code) {
      this.couponFeedback = 'Enter a coupon code first.';
      return;
    }

    this.appliedCoupon = code.toUpperCase();
    this.couponFeedback = 'Coupon added. The backend checks it and consumes its use only when you create the order.';
    this.checkoutError = '';
  }

  removeCoupon(): void {
    this.appliedCoupon = '';
    this.couponInput = '';
    this.couponFeedback = 'Coupon removed.';
    this.checkoutError = '';
  }

  removeProduct(productId: number): void {
    this.cartService.remove(productId);
    this.cartFeedback = 'Product removed from cart.';
  }

  checkout(): void {
    if (this.submitting || !this.products.length) {
      return;
    }
    if (!this.isAuthenticated) {
      this.checkoutError = 'Sign in before creating a checkout order.';
      return;
    }

    this.submitting = true;
    this.checkoutError = '';
    this.cartFeedback = '';
    const products = [...this.products];
    this.checkoutService.createOrder({
      productIds: products.map(product => product.id),
      couponCode: this.appliedCoupon || null
    }).subscribe({
      next: result => {
        this.checkoutResult = result;
        this.completedProducts = products;
        this.paymentStatus = 'PENDING';
        this.paymentMessage = 'Your order is ready. Payment is pending until Razorpay confirms it.';
        if (this.appliedCoupon) {
          this.couponFeedback = `Coupon ${this.appliedCoupon} was accepted by checkout.`;
        }
        this.cartService.clear();
        this.appliedCoupon = '';
        this.couponInput = '';
        this.submitting = false;
        this.changeDetector.markForCheck();
      },
      error: error => {
        const message = this.errorMessage(error);
        this.checkoutError = message;
        if (this.appliedCoupon && /coupon|usage limit|validity period/i.test(message)) {
          this.couponFeedback = `Coupon could not be applied: ${message}`;
        }
        this.submitting = false;
        this.changeDetector.markForCheck();
      }
    });
  }

  openLogin(): void {
    void this.router.navigate(['/login']);
  }

  payNow(): void {
    const order = this.checkoutResult;
    if (!order || this.paymentInProgress || this.paymentStatus === 'SUCCESS') {
      return;
    }

    this.paymentInProgress = true;
    this.paymentStatus = 'PROCESSING';
    this.paymentMessage = 'Preparing secure Razorpay checkout…';
    this.changeDetector.markForCheck();
    this.paymentService.createPaymentOrder(order.orderId).subscribe({
      next: paymentOrder => this.openPaymentCheckout(order.orderId, paymentOrder),
      error: error => this.failPayment(this.errorMessage(
        error,
        'Could not create a payment attempt. Confirm the backend Razorpay Test Mode configuration, then retry.'
      ))
    });
  }

  private openPaymentCheckout(orderId: number, paymentOrder: CreatePaymentOrderResponse): void {
    if (paymentOrder.eduStoreOrderId !== orderId || !Number.isSafeInteger(paymentOrder.paymentId)
      || paymentOrder.paymentId <= 0 || !Number.isSafeInteger(paymentOrder.amountPaise)
      || paymentOrder.amountPaise <= 0 || paymentOrder.currency !== 'INR'
      || !paymentOrder.razorpayOrderId || !paymentOrder.keyId?.startsWith('rzp_test_')) {
      this.failPayment('Payment configuration is missing, invalid, or not using a Razorpay Test Mode key.');
      return;
    }

    let callbackHandled = false;
    const handleFailure = (failure?: RazorpayFailure): void => {
      if (callbackHandled) {
        return;
      }
      callbackHandled = true;
      const description = failure?.error?.description;
      this.failPayment(typeof description === 'string' && description.trim()
        ? description
        : 'Payment failed or was cancelled. You can retry this order.');
    };
    const options: RazorpayCheckoutOptions = {
      key: paymentOrder.keyId,
      amount: paymentOrder.amountPaise,
      currency: paymentOrder.currency,
      name: 'edtech',
      description: this.completedProducts.map(product => product.title).join(', ') || `Order #${orderId}`,
      order_id: paymentOrder.razorpayOrderId,
      handler: response => {
        if (callbackHandled) {
          return;
        }
        callbackHandled = true;
        this.verifyPayment(orderId, paymentOrder, response);
      },
      modal: {
        ondismiss: () => handleFailure()
      }
    };

    this.paymentMessage = 'Loading Razorpay Checkout…';
    this.changeDetector.markForCheck();
    void this.razorpayCheckout.launch(options, handleFailure).then(() => {
      if (!callbackHandled) {
        this.paymentMessage = 'Complete payment in the Razorpay window. edtech will verify the result before granting access.';
        this.changeDetector.markForCheck();
      }
    }).catch(() => {
      handleFailure();
      if (this.paymentStatus === 'FAILED') {
        this.paymentMessage = 'Razorpay Checkout could not be loaded. Check your connection and retry.';
        this.changeDetector.markForCheck();
      }
    });
  }

  private verifyPayment(orderId: number, paymentOrder: CreatePaymentOrderResponse, callback: RazorpayCheckoutResponse): void {
    if (!callback.razorpay_payment_id || callback.razorpay_order_id !== paymentOrder.razorpayOrderId
      || !callback.razorpay_signature) {
      this.failPayment('Razorpay returned incomplete payment details. Please retry.');
      return;
    }

    this.paymentMessage = 'Payment response received. Verifying it with edtech…';
    this.changeDetector.markForCheck();
    this.paymentService.verifyPayment(paymentOrder.paymentId, callback).subscribe({
      next: result => {
        if (result.paymentId !== paymentOrder.paymentId || result.eduStoreOrderId !== orderId) {
          this.failPayment('The verified payment did not match this order. Please contact support.');
          return;
        }
        this.paymentInProgress = false;
        if (result.captured && result.status === 'CAPTURED' && result.orderStatus === 'PAID') {
          this.paymentStatus = 'SUCCESS';
          this.paymentMessage = 'Payment successful and verified. Your purchased content is now available in My Library.';
        } else {
          this.paymentStatus = 'PENDING';
          this.paymentMessage = `Payment is ${result.status.toLowerCase()}, not captured yet. Access is granted only after capture is confirmed; you can retry shortly.`;
        }
        this.changeDetector.markForCheck();
      },
      error: error => this.failPayment(this.errorMessage(error, 'Payment verification failed. You can retry this order.'))
    });
  }

  private failPayment(message: string): void {
    this.paymentInProgress = false;
    this.paymentStatus = 'FAILED';
    this.paymentMessage = message;
    this.changeDetector.markForCheck();
  }

  private responseAmount(pattern: RegExp): number | null {
    const match = this.checkoutResult?.message.match(pattern);
    return match ? Number(match[1]) : null;
  }

  private errorMessage(error: unknown, fallback = 'Checkout could not be completed. Please review your cart and try again.'): string {
    if (error instanceof HttpErrorResponse) {
      const body = error.error as { message?: unknown; detail?: unknown } | null;
      const serverMessage = body?.message ?? body?.detail;
      if (typeof serverMessage === 'string' && serverMessage.trim()) {
        return serverMessage;
      }
    }
    return fallback;
  }
}