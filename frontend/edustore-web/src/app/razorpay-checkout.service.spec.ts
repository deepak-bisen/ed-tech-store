import { TestBed } from '@angular/core/testing';
import {
  RazorpayCheckoutOptions,
  RazorpayCheckoutResponse,
  RazorpayCheckoutService,
  RazorpayFailure
} from './razorpay-checkout.service';

describe('RazorpayCheckoutService', () => {
  let service: RazorpayCheckoutService;
  let previousRazorpay: PropertyDescriptor | undefined;

  beforeEach(() => {
    previousRazorpay = Object.getOwnPropertyDescriptor(window, 'Razorpay');
    Reflect.deleteProperty(window, 'Razorpay');
    document.querySelectorAll('script[data-razorpay-checkout]').forEach(script => script.remove());
    TestBed.configureTestingModule({});
    service = TestBed.inject(RazorpayCheckoutService);
  });

  afterEach(() => {
    document.querySelectorAll('script[data-razorpay-checkout]').forEach(script => script.remove());
    if (previousRazorpay) {
      Object.defineProperty(window, 'Razorpay', previousRazorpay);
    } else {
      Reflect.deleteProperty(window, 'Razorpay');
    }
  });

  const options: RazorpayCheckoutOptions = {
    key: 'rzp_test_public',
    amount: 4800,
    currency: 'INR',
    name: 'EduStore',
    description: 'Study materials',
    order_id: 'order_test_7',
    handler: (_response: RazorpayCheckoutResponse) => undefined,
    modal: { ondismiss: () => undefined }
  };

  it('loads the hosted checkout script and opens it with the configured order', async () => {
    let receivedOptions: RazorpayCheckoutOptions | undefined;
    let failureHandler: ((failure: RazorpayFailure) => void) | undefined;
    let opened = false;
    class FakeRazorpay {
      constructor(received: RazorpayCheckoutOptions) {
        receivedOptions = received;
      }

      on(_event: 'payment.failed', handler: (failure: RazorpayFailure) => void): void {
        failureHandler = handler;
      }

      open(): void {
        opened = true;
      }
    }
    const launch = service.launch(options, () => undefined);
    const script = document.querySelector<HTMLScriptElement>('script[data-razorpay-checkout]');
    expect(script?.src).toBe('https://checkout.razorpay.com/v1/checkout.js');
    Object.defineProperty(window, 'Razorpay', { configurable: true, writable: true, value: FakeRazorpay });
    script!.dispatchEvent(new Event('load'));
    await launch;

    expect(receivedOptions).toBe(options);
    expect(opened).toBe(true);
    expect(failureHandler).toBeDefined();
  });

  it('rejects when the hosted checkout script cannot be loaded', async () => {
    const launch = service.launch(options, () => undefined);
    const script = document.querySelector<HTMLScriptElement>('script[data-razorpay-checkout]');
    script!.dispatchEvent(new Event('error'));

    await expect(launch).rejects.toThrow('Razorpay Checkout script could not be loaded');
  });
});