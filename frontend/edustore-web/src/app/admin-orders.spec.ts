import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Subject, of, throwError } from 'rxjs';
import { vi } from 'vitest';
import { AdminOrdersPage } from './admin-orders';
import { AdminOrder, AdminOrdersService } from './admin-orders.service';

describe('AdminOrdersPage', () => {
  let filters: unknown;
  let service: { getOrders: ReturnType<typeof vi.fn> };

  beforeEach(async () => {
    filters = undefined;
    service = { getOrders: vi.fn().mockImplementation((value: unknown) => {
      filters = value;
      return of([{
        orderId: 31,
        customerEmail: 'student@example.test',
        orderDate: '2026-11-30T12:00:00',
        totalPaise: 12500,
        orderStatus: 'PAID',
        paymentStatus: 'CAPTURED',
        paymentProvider: 'RAZORPAY'
      }]);
    }) };
    await TestBed.configureTestingModule({
      imports: [AdminOrdersPage],
      providers: [provideRouter([]), { provide: AdminOrdersService, useValue: service }]
    }).compileComponents();
  });

  it('shows order/customer/status fields and supports applying filters', () => {
    const fixture = TestBed.createComponent(AdminOrdersPage);
    fixture.componentInstance.filters = { from: '2026-11-01', to: '2026-11-30', orderStatus: 'PAID', paymentStatus: 'CAPTURED' };
    fixture.detectChanges();

    const content = (fixture.nativeElement as HTMLElement).textContent;
    expect(content).toContain('#31');
    expect(content).toContain('student@example.test');
    expect(content).toContain('PAID');
    expect(content).toContain('CAPTURED');
    expect(content).toContain('RAZORPAY');
    expect(filters).toEqual({ from: '2026-11-01', to: '2026-11-30', orderStatus: 'PAID', paymentStatus: 'CAPTURED' });
  });

  it('shows an empty state when no orders match', async () => {
    service.getOrders.mockReturnValue(of([]));
    const fixture = TestBed.createComponent(AdminOrdersPage);
    fixture.detectChanges();
    await fixture.whenStable();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain('No orders match the selected filters.');
  });

  it('rejects reversed date filters without requesting data', () => {
    const fixture = TestBed.createComponent(AdminOrdersPage);
    fixture.componentInstance.filters = { from: '2026-11-30', to: '2026-11-01' };
    fixture.detectChanges();

    expect(fixture.componentInstance.error).toContain('From date must not be after to date.');
    expect(service.getOrders).not.toHaveBeenCalled();
  });

  it('blocks overlapping Apply and Clear attempts and preserves the request filter snapshot', () => {
    const pending = new Subject<AdminOrder[]>();
    service.getOrders.mockReturnValue(pending);
    const fixture = TestBed.createComponent(AdminOrdersPage);
    fixture.componentInstance.filters = { from: '2026-11-01', to: '', orderStatus: 'PAID', paymentStatus: '' };
    fixture.detectChanges();
    const page = fixture.componentInstance;
    const requestFilters = service.getOrders.mock.calls[0][0] as {
      from: string; to: string; orderStatus: string; paymentStatus: string;
    };
    const content = fixture.nativeElement as HTMLElement;

    expect(page.loading).toBe(true);
    expect(content.querySelector<HTMLFieldSetElement>('.filter-fields')?.disabled).toBe(true);
    expect(Array.from(content.querySelectorAll<HTMLInputElement | HTMLSelectElement>('.filters input, .filters select'))
      .map(control => [control.name, control.matches(':disabled')])).toEqual([
      ['from', true], ['to', true], ['orderStatus', true], ['paymentStatus', true]
    ]);
    expect(Array.from(content.querySelectorAll<HTMLButtonElement>('.filter-actions button'))
      .every(button => button.disabled)).toBe(true);

    page.filters.from = '2026-11-20';
    page.loadOrders();
    page.clearFilters();

    expect(service.getOrders).toHaveBeenCalledTimes(1);
    expect(requestFilters.from).toBe('2026-11-01');
    expect(requestFilters.orderStatus).toBe('PAID');
    expect(requestFilters).not.toBe(page.filters);

    pending.next([]);
    pending.complete();
    expect(page.loading).toBe(false);
    expect(page.orders).toEqual([]);
  });

  it('allows Apply to retry manually after a read error and clears loading on the second result', () => {
    service.getOrders
      .mockReturnValueOnce(throwError(() => new HttpErrorResponse({ status: 500 })))
      .mockReturnValueOnce(of([]));
    const fixture = TestBed.createComponent(AdminOrdersPage);
    fixture.detectChanges();
    const page = fixture.componentInstance;

    expect(page.loading).toBe(false);
    expect(page.error).toContain('Orders could not be loaded');
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Orders could not be loaded');
    const apply = (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('.apply-filters');

    expect(apply).not.toBeNull();
    apply?.click();
    fixture.detectChanges();

    expect(service.getOrders).toHaveBeenCalledTimes(2);
    expect(page.loading).toBe(false);
    expect(page.error).toBe('');
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('No orders match the selected filters.');
  });
});