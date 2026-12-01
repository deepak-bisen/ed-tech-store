import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { CreatePaymentOrderResponse, PaymentService, VerifyPaymentResponse } from './payment.service';

describe('PaymentService', () => {
  let service: PaymentService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(PaymentService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('creates a payment order using only the EduStore order ID', () => {
    const response: CreatePaymentOrderResponse = {
      paymentId: 7,
      eduStoreOrderId: 123,
      razorpayOrderId: 'order_test_7',
      amountPaise: 4800,
      currency: 'INR',
      keyId: 'rzp_test_public',
      status: 'CREATED'
    };
    let result: CreatePaymentOrderResponse | undefined;

    service.createPaymentOrder(123).subscribe(value => result = value);

    const request = http.expectOne('/api/v1/payments/create-order');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({ orderId: 123 });
    request.flush(response);
    expect(result).toEqual(response);
  });

  it('sends Razorpay callback identifiers to the existing verification endpoint', () => {
    const response: VerifyPaymentResponse = {
      paymentId: 7,
      eduStoreOrderId: 123,
      razorpayPaymentId: 'pay_test_7',
      status: 'CAPTURED',
      orderStatus: 'PAID',
      captured: true
    };
    let result: VerifyPaymentResponse | undefined;

    service.verifyPayment(7, {
      razorpay_payment_id: 'pay_test_7',
      razorpay_order_id: 'order_test_7',
      razorpay_signature: 'callback-signature'
    }).subscribe(value => result = value);

    const request = http.expectOne('/api/v1/payments/verify');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({
      paymentId: 7,
      razorpayOrderId: 'order_test_7',
      razorpayPaymentId: 'pay_test_7',
      razorpaySignature: 'callback-signature'
    });
    request.flush(response);
    expect(result).toEqual(response);
  });
});