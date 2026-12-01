import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Observable, Subject, of, throwError } from 'rxjs';
import { AuthService } from './auth.service';
import { CartService } from './cart.service';
import { CheckoutResponse, CheckoutService } from './checkout.service';
import { CreatePaymentOrderResponse, PaymentService, VerifyPaymentResponse } from './payment.service';
import { Product } from './product.model';
import { RazorpayCheckoutOptions, RazorpayCheckoutResponse, RazorpayCheckoutService, RazorpayFailure } from './razorpay-checkout.service';
import { CartPage } from './cart';

describe('CartPage', () => {
  const product: Product = {
    id: 20,
    title: 'Math Pack',
    description: 'Algebra and geometry notes',
    productType: 'SUBJECT',
    pricePaise: 14900,
    accessDays: null,
    chapters: [{ id: 4, title: 'Algebra', chapterNumber: 1, description: null, free: false, subjectId: 3 }]
  };
  const response: CheckoutResponse = {
    orderId: 81,
    status: 'PENDING',
    subtotalPaise: 14900,
    discountPaise: 3000,
    gstPaise: 1815,
    totalPaise: 11800,
    message: 'Order created. Upgrade credit: 2000 paise; coupon discount: 1000 paise.'
  };
  const paymentOrder: CreatePaymentOrderResponse = {
    paymentId: 91,
    eduStoreOrderId: 81,
    razorpayOrderId: 'order_test_91',
    amountPaise: 11800,
    currency: 'INR',
    keyId: 'rzp_test_public',
    status: 'CREATED'
  };
  const capturedPayment: VerifyPaymentResponse = {
    paymentId: 91,
    eduStoreOrderId: 81,
    razorpayPaymentId: 'pay_test_91',
    status: 'CAPTURED',
    orderStatus: 'PAID',
    captured: true
  };
  let cart: CartService;
  let createOrder: (request: { productIds: number[]; couponCode?: string | null }) => Observable<CheckoutResponse>;
  let createPaymentOrder: (orderId: number) => Observable<CreatePaymentOrderResponse>;
  let verifyPayment: (paymentId: number, callback: RazorpayCheckoutResponse) => Observable<VerifyPaymentResponse>;
  let launchCheckout: (options: RazorpayCheckoutOptions, onFailure: (failure: RazorpayFailure) => void) => Promise<void>;
  let checkoutOptions: RazorpayCheckoutOptions | undefined;
  let checkoutFailureHandler: ((failure: RazorpayFailure) => void) | undefined;
  let paymentCreateOrderIds: number[];
  let authenticated: boolean;

  beforeEach(async () => {
    authenticated = true;
    cart = new CartService();
    cart.clear();
    createOrder = () => of(response);
    createPaymentOrder = () => of(paymentOrder);
    verifyPayment = () => of(capturedPayment);
    launchCheckout = (options, onFailure) => {
      checkoutOptions = options;
      checkoutFailureHandler = onFailure;
      return Promise.resolve();
    };
    checkoutOptions = undefined;
    checkoutFailureHandler = undefined;
    paymentCreateOrderIds = [];
    await TestBed.configureTestingModule({
      imports: [CartPage],
      providers: [
        provideRouter([]),
        { provide: CartService, useValue: cart },
        { provide: CheckoutService, useValue: { createOrder: (request: { productIds: number[]; couponCode?: string | null }) => createOrder(request) } },
        { provide: PaymentService, useValue: {
          createPaymentOrder: (orderId: number) => {
            paymentCreateOrderIds.push(orderId);
            return createPaymentOrder(orderId);
          },
          verifyPayment: (paymentId: number, callback: RazorpayCheckoutResponse) => verifyPayment(paymentId, callback)
        } },
        { provide: RazorpayCheckoutService, useValue: { launch: (options: RazorpayCheckoutOptions, onFailure: (failure: RazorpayFailure) => void) => launchCheckout(options, onFailure) } },
        { provide: AuthService, useValue: { isAuthenticated: () => authenticated } }
      ]
    }).compileComponents();
  });

  function createPage(withProduct = true): { fixture: ReturnType<typeof TestBed.createComponent<CartPage>>; page: HTMLElement; component: CartPage } {
    if (withProduct) cart.add(product);
    const fixture = TestBed.createComponent(CartPage);
    fixture.detectChanges();
    return { fixture, page: fixture.nativeElement as HTMLElement, component: fixture.componentInstance };
  }

  it('shows an empty-cart state', () => {
    expect(createPage(false).page.textContent).toContain('Your cart is empty');
  });

  it('shows product details and removes a selected item', () => {
    const { fixture, page } = createPage();
    expect(page.textContent).toContain('Math Pack');
    expect(page.textContent).toContain('Algebra');
    page.querySelector<HTMLButtonElement>('.remove-button')!.click();
    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Your cart is empty');
  });

  it('stages and removes a coupon without calling checkout', () => {
    let checkoutCalls = 0;
    createOrder = () => { checkoutCalls++; return of(response); };
    const { fixture, page } = createPage();
    const input = page.querySelector<HTMLInputElement>('#coupon-code')!;
    input.value = ' test20 ';
    input.dispatchEvent(new Event('input'));
    page.querySelector<HTMLButtonElement>('.coupon-entry button')!.click();
    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Ready for checkout: TEST20');
    expect(checkoutCalls).toBe(0);
    (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('.coupon-entry button')!.click();
    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Coupon removed.');
  });

  it('creates an order with product IDs and coupon, then displays backend pricing and upgrade credit', () => {
    let request: { productIds: number[]; couponCode?: string | null } | undefined;
    createOrder = body => { request = body; return of(response); };
    const { fixture, page } = createPage();
    const component = fixture.componentInstance;
    component.couponInput = 'SAVE10';
    component.applyCoupon();
    component.checkout();
    fixture.detectChanges();

    const text = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(request).toEqual({ productIds: [20], couponCode: 'SAVE10' });
    expect(text).toContain('Order #81');
    expect(text).toContain('Product subtotal');
    expect(text).toContain('Upgrade credit');
    expect(text).toContain('Coupon discount');
    expect(text).toContain('Total discounts');
    expect(text).toContain('Taxable base');
    expect(text).toContain('₹118.00');
    expect(cart.items).toEqual([]);
  });

  it('shows coupon validation errors returned by checkout and preserves the cart', () => {
    createOrder = () => throwError(() => new HttpErrorResponse({
      status: 400,
      error: { message: 'Coupon is inactive or outside validity period' }
    }));
    const { fixture, component } = createPage();
    component.couponInput = 'EXPIRED';
    component.applyCoupon();
    component.checkout();
    fixture.detectChanges();

    const text = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(text).toContain('Coupon could not be applied');
    expect(text).toContain('outside validity period');
    expect(cart.count).toBe(1);
  });

  it('shows checkout errors without losing cart products', () => {
    createOrder = () => throwError(() => new Error('network error'));
    const { fixture } = createPage();
    fixture.componentInstance.checkout();
    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Checkout could not be completed');
    expect(cart.count).toBe(1);
  });

  it('shows a submitting state and prevents repeated requests', () => {
    const pending = new Subject<CheckoutResponse>();
    let calls = 0;
    createOrder = () => { calls++; return pending.asObservable(); };
    const { fixture, page, component } = createPage();
    page.querySelector<HTMLButtonElement>('.checkout-panel .primary-action')!.click();
    fixture.detectChanges();
    component.checkout();
    fixture.detectChanges();
    expect(calls).toBe(1);
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Creating order');
    pending.next(response);
    fixture.detectChanges();
  });

  it('requires sign-in before creating a checkout order', () => {
    authenticated = false;
    let calls = 0;
    createOrder = () => { calls++; return of(response); };
    cart.add(product);
    const fixture = TestBed.createComponent(CartPage);
    fixture.componentInstance.checkout();
    fixture.detectChanges();
    expect(calls).toBe(0);
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Sign in before creating');
  });

  it('creates a payment order from the EduStore order and verifies a successful Razorpay callback', async () => {
    let verifyRequest: { paymentId: number; callback: RazorpayCheckoutResponse } | undefined;
    verifyPayment = (paymentId, callback) => {
      verifyRequest = { paymentId, callback };
      return of(capturedPayment);
    };
    const { fixture, component } = createPage();
    component.checkout();
    component.payNow();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(paymentCreateOrderIds).toEqual([81]);
    expect(checkoutOptions).toMatchObject({
      key: 'rzp_test_public',
      amount: 11800,
      currency: 'INR',
      order_id: 'order_test_91'
    });
    checkoutOptions!.handler({
      razorpay_payment_id: 'pay_test_91',
      razorpay_order_id: 'order_test_91',
      razorpay_signature: 'signed-callback-value'
    });
    fixture.detectChanges();

    expect(verifyRequest).toEqual({
      paymentId: 91,
      callback: {
        razorpay_payment_id: 'pay_test_91',
        razorpay_order_id: 'order_test_91',
        razorpay_signature: 'signed-callback-value'
      }
    });
    expect(component.paymentStatus).toBe('SUCCESS');
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Payment successful');
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('View My Library');
  });

  it('does not show success when backend payment verification fails', () => {
    verifyPayment = () => throwError(() => new HttpErrorResponse({
      status: 400,
      error: { message: 'Invalid Razorpay payment signature' }
    }));
    const { fixture, component } = createPage();
    component.checkout();
    component.payNow();
    checkoutOptions!.handler({
      razorpay_payment_id: 'pay_test_91',
      razorpay_order_id: 'order_test_91',
      razorpay_signature: 'invalid-signature'
    });
    fixture.detectChanges();

    expect(component.paymentStatus).toBe('FAILED');
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Invalid Razorpay payment signature');
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Retry Payment');
  });

  it('keeps authorized payments pending until the backend confirms capture', () => {
    verifyPayment = () => of({
      ...capturedPayment,
      status: 'AUTHORIZED',
      orderStatus: 'PENDING_PAYMENT',
      captured: false
    });
    const { fixture, component } = createPage();
    component.checkout();
    component.payNow();
    checkoutOptions!.handler({
      razorpay_payment_id: 'pay_test_91',
      razorpay_order_id: 'order_test_91',
      razorpay_signature: 'signed-callback-value'
    });
    fixture.detectChanges();

    expect(component.paymentStatus).toBe('PENDING');
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('not captured yet');
    expect((fixture.nativeElement as HTMLElement).textContent).not.toContain('Payment successful');
  });

  it('shows the provider payment-failed event and keeps retry available', () => {
    const { fixture, component } = createPage();
    component.checkout();
    component.payNow();
    checkoutFailureHandler!({ error: { description: 'Payment was declined' } });
    fixture.detectChanges();

    expect(component.paymentStatus).toBe('FAILED');
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Payment was declined');
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Retry Payment');
  });

  it('handles checkout cancellation and allows a retry through the backend payment-order API', async () => {
    const { fixture, component } = createPage();
    component.checkout();
    component.payNow();
    await fixture.whenStable();
    checkoutOptions!.modal.ondismiss();
    fixture.detectChanges();
    expect(component.paymentStatus).toBe('FAILED');
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('cancelled');

    component.payNow();
    await fixture.whenStable();
    expect(paymentCreateOrderIds).toEqual([81, 81]);
    expect(component.paymentInProgress).toBe(true);
  });

  it('shows create-payment API errors and prevents duplicate Pay Now requests while loading', () => {
    const pending = new Subject<CreatePaymentOrderResponse>();
    createPaymentOrder = () => pending.asObservable();
    const { fixture, component } = createPage();
    component.checkout();
    component.payNow();
    component.payNow();
    fixture.detectChanges();
    expect(paymentCreateOrderIds).toEqual([81]);
    expect(component.paymentInProgress).toBe(true);

    pending.error(new HttpErrorResponse({ status: 503, error: { detail: 'Razorpay payment configuration is incomplete' } }));
    fixture.detectChanges();
    expect(component.paymentStatus).toBe('FAILED');
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Razorpay payment configuration is incomplete');
  });

  it('refuses to open Razorpay Checkout when the backend does not provide a Test Mode key', () => {
    createPaymentOrder = () => of({ ...paymentOrder, keyId: 'rzp_live_public' });
    let launches = 0;
    launchCheckout = () => { launches++; return Promise.resolve(); };
    const { fixture, component } = createPage();
    component.checkout();
    component.payNow();
    fixture.detectChanges();

    expect(launches).toBe(0);
    expect(component.paymentStatus).toBe('FAILED');
    expect(component.paymentMessage).toContain('Test Mode key');
  });
});