import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { AdminProductsService } from './admin-products.service';

describe('AdminProductsService', () => {
  let service: AdminProductsService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(AdminProductsService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('creates a product with the existing backend fields and paise amount', () => {
    const request = {
      title: 'Chapter notes',
      description: 'Study notes',
      productType: 'CHAPTER' as const,
      pricePaise: 1234,
      accessDays: null
    };
    service.createProduct(request).subscribe();

    const call = http.expectOne('/api/v1/admin/products');
    expect(call.request.method).toBe('POST');
    expect(call.request.body).toEqual(request);
    call.flush({ id: 8, ...request, chapters: [] });
  });

  it('uses the existing chapter, subject, and class mapping endpoints', () => {
    service.mapChapter(8, 41).subscribe();
    const chapter = http.expectOne('/api/v1/admin/products/8/chapters');
    expect(chapter.request.body).toEqual({ chapterId: 41 });
    chapter.flush(null);

    service.mapSubject(8, 17).subscribe();
    const subject = http.expectOne('/api/v1/admin/products/8/subjects');
    expect(subject.request.body).toEqual({ subjectId: 17 });
    subject.flush(null);

    service.mapClass(8, 5).subscribe();
    const schoolClass = http.expectOne('/api/v1/admin/products/8/classes');
    expect(schoolClass.request.body).toEqual({ classId: 5 });
    schoolClass.flush(null);
  });
});