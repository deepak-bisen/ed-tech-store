import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Subject, of, throwError } from 'rxjs';
import { vi } from 'vitest';
import { AdminCatalogService } from './admin-catalog.service';
import { AdminProductsPage } from './admin-products';
import { AdminProductsService } from './admin-products.service';
import { Product, ProductType } from './product.model';
import { ProductService } from './product.service';

type MockFunction = ReturnType<typeof vi.fn>;

describe('AdminProductsPage', () => {
  let catalogService: {
    getBoards: MockFunction;
    getClasses: MockFunction;
    getSubjects: MockFunction;
    getChapters: MockFunction;
  };
  let adminProductsService: {
    createProduct: MockFunction;
    mapChapter: MockFunction;
    mapSubject: MockFunction;
    mapClass: MockFunction;
  };
  let productService: { getProducts: MockFunction };

  const product = (id: number, productType: ProductType, accessDays: number | null = null): Product => ({
    id,
    title: `Product ${id}`,
    description: null,
    productType,
    pricePaise: 1234,
    accessDays,
    chapters: []
  });

  beforeEach(async () => {
    catalogService = {
      getBoards: vi.fn().mockReturnValue(of([{ id: 1, name: 'Board A', code: 'A', description: null, active: true }])),
      getClasses: vi.fn().mockReturnValue(of([{ id: 10, name: 'Class 10', classNumber: 10, boardId: 1, active: true }])),
      getSubjects: vi.fn().mockReturnValue(of([{ id: 100, name: 'Maths', code: 'M', description: null, classId: 10, active: true }])),
      getChapters: vi.fn().mockReturnValue(of([{
        id: 1000, title: 'Algebra', chapterNumber: 1, description: null, subjectId: 100, free: false, active: true, hasPdf: true
      }]))
    };
    adminProductsService = {
      createProduct: vi.fn().mockReturnValue(of(product(50, 'CHAPTER'))),
      mapChapter: vi.fn().mockReturnValue(of(undefined)),
      mapSubject: vi.fn().mockReturnValue(of(undefined)),
      mapClass: vi.fn().mockReturnValue(of(undefined))
    };
    productService = { getProducts: vi.fn().mockReturnValue(of([])) };

    await TestBed.configureTestingModule({
      imports: [AdminProductsPage],
      providers: [
        provideRouter([]),
        { provide: AdminCatalogService, useValue: catalogService },
        { provide: AdminProductsService, useValue: adminProductsService },
        { provide: ProductService, useValue: productService }
      ]
    }).compileComponents();
  });

  function render(productType: ProductType = 'CHAPTER'): ComponentFixture<AdminProductsPage> {
    const fixture = TestBed.createComponent(AdminProductsPage);
    fixture.componentInstance.productType = productType;
    fixture.detectChanges();
    return fixture;
  }

  function fillChapterProduct(page: AdminProductsPage): void {
    page.title = 'Algebra notes';
    page.priceRupees = '12.34';
    page.selectedBoardId = 1;
    page.selectedClassId = 10;
    page.selectedSubjectId = 100;
    page.selectedChapterId = 1000;
  }

  it('shows only fields relevant to the selected product type and the effective pass duration', () => {
    const chapterFixture = render();
    const subjectFixture = render('SUBJECT');
    const monthlyFixture = render('MONTHLY_PASS');
    const annualFixture = render('ANNUAL_PASS');

    const chapterContent = chapterFixture.nativeElement as HTMLElement;
    const subjectContent = subjectFixture.nativeElement as HTMLElement;
    const monthlyContent = monthlyFixture.nativeElement as HTMLElement;
    const annualContent = annualFixture.nativeElement as HTMLElement;
    expect(chapterFixture.componentInstance.productTypes.map(type => type.value)).toEqual([
      'CHAPTER', 'SUBJECT', 'BUNDLE', 'MONTHLY_PASS', 'ANNUAL_PASS'
    ]);
    expect(chapterContent.querySelector('#chapter')).not.toBeNull();
    expect(subjectContent.querySelector('#subject')).not.toBeNull();
    expect(subjectContent.querySelector('#chapter')).toBeNull();
    expect(monthlyFixture.componentInstance.effectiveDuration).toBe(30);
    expect(monthlyContent.textContent).toContain('30 days');
    expect(monthlyContent.querySelector('#subject')).toBeNull();
    expect(annualFixture.componentInstance.effectiveDuration).toBe(365);
    expect(annualContent.textContent).toContain('365 days');
  });

  it('retries the initial product and catalogue reads after a recoverable failure', () => {
    productService.getProducts
      .mockReturnValueOnce(throwError(() => new Error('unavailable')))
      .mockReturnValueOnce(of([]));
    const fixture = render();
    expect(fixture.componentInstance.initialLoadError).toBe(true);
    const retry = (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('.products-retry');

    expect(retry).not.toBeNull();
    retry?.click();
    fixture.detectChanges();

    expect(productService.getProducts).toHaveBeenCalledTimes(2);
    expect(fixture.componentInstance.loading).toBe(false);
    expect(fixture.componentInstance.initialLoadError).toBe(false);
    expect((fixture.nativeElement as HTMLElement).textContent).not.toContain('Could not load products and catalogue options.');
  });

  it('creates a chapter product with its selected chapter and INR converted to paise', () => {
    const page = render().componentInstance;
    fillChapterProduct(page);
    page.saveProduct();

    expect(adminProductsService.createProduct).toHaveBeenCalledWith({
      title: 'Algebra notes', description: null, productType: 'CHAPTER', pricePaise: 1234, accessDays: null
    });
    expect(adminProductsService.mapChapter).toHaveBeenCalledWith(50, 1000);
    expect(page.message).toContain('all inclusions were saved');
  });

  it('creates a subject product using the selected subject mapping', () => {
    const page = render().componentInstance;
    page.title = 'Maths subject';
    page.priceRupees = '250';
    page.productType = 'SUBJECT';
    page.selectedBoardId = 1;
    page.selectedClassId = 10;
    page.selectedSubjectId = 100;
    page.saveProduct();

    expect(adminProductsService.createProduct).toHaveBeenCalledWith(expect.objectContaining({
      productType: 'SUBJECT', pricePaise: 25000
    }));
    expect(adminProductsService.mapSubject).toHaveBeenCalledWith(50, 100);
  });

  it('creates a bundle with multiple selected subject and chapter inclusions', () => {
    const page = render().componentInstance;
    page.title = 'Maths bundle';
    page.priceRupees = '99.99';
    page.productType = 'BUNDLE';
    page.selectedBoardId = 1;
    page.selectedClassId = 10;
    page.bundleSubjectIds = [100];
    page.bundleChapterIds = [1000];
    page.saveProduct();

    expect(adminProductsService.mapSubject).toHaveBeenCalledWith(50, 100);
    expect(adminProductsService.mapChapter).toHaveBeenCalledWith(50, 1000);
    expect(page.message).toContain('all inclusions were saved');
  });

  it('maps monthly and annual passes to their selected class with fixed effective durations', () => {
    const page = render().componentInstance;
    adminProductsService.createProduct
      .mockReturnValueOnce(of(product(51, 'MONTHLY_PASS', 30)))
      .mockReturnValueOnce(of(product(52, 'ANNUAL_PASS', 365)));

    page.title = 'Monthly class pass';
    page.priceRupees = '499';
    page.productType = 'MONTHLY_PASS';
    page.selectedBoardId = 1;
    page.selectedClassId = 10;
    page.saveProduct();
    expect(adminProductsService.createProduct.mock.calls[0][0].accessDays).toBe(30);
    expect(adminProductsService.mapClass).toHaveBeenCalledWith(51, 10);

    page.title = 'Annual class pass';
    page.priceRupees = '999';
    page.productType = 'ANNUAL_PASS';
    page.selectedBoardId = 1;
    page.selectedClassId = 10;
    page.saveProduct();
    expect(adminProductsService.createProduct.mock.calls[1][0].accessDays).toBe(365);
    expect(adminProductsService.mapClass).toHaveBeenCalledWith(52, 10);
  });

  it('rejects missing required fields, negative or malformed prices, and missing mappings', () => {
    const page = render().componentInstance;
    page.priceRupees = '10';
    page.saveProduct();
    expect(page.error).toContain('Product name is required');

    page.title = 'Valid name';
    page.priceRupees = '-1';
    page.saveProduct();
    expect(page.error).toContain('non-negative INR price');

    page.priceRupees = '10.123';
    page.saveProduct();
    expect(page.error).toContain('non-negative INR price');

    page.priceRupees = '10.00';
    page.saveProduct();
    expect(page.error).toContain('Select a board, class, subject, and chapter');
    expect(adminProductsService.createProduct).not.toHaveBeenCalled();
  });

  it('shows API errors and prevents duplicate submission while the create request is pending', () => {
    const page = render().componentInstance;
    fillChapterProduct(page);
    adminProductsService.createProduct.mockReturnValue(throwError(() => new HttpErrorResponse({ error: { message: 'Price rejected' } })));
    page.saveProduct();
    expect(page.error).toBe('Price rejected');

    const pending = new Subject<Product>();
    adminProductsService.createProduct.mockReturnValue(pending.asObservable());
    page.saveProduct();
    page.saveProduct();
    expect(page.saving).toBe(true);
    expect(adminProductsService.createProduct).toHaveBeenCalledTimes(2);
    pending.next(product(50, 'CHAPTER'));
    pending.complete();
    expect(page.saving).toBe(false);
  });

  it('allows retrying failed mappings without creating a duplicate product', () => {
    const page = render().componentInstance;
    fillChapterProduct(page);
    adminProductsService.mapChapter
      .mockReturnValueOnce(throwError(() => new HttpErrorResponse({ status: 409 })))
      .mockReturnValueOnce(of(undefined));
    page.saveProduct();
    expect(page.pendingProductId).toBe(50);
    expect(page.mappingFailures.length).toBe(1);
    expect(page.error).toContain('do not create the product again');

    page.retryFailedMappings();
    expect(adminProductsService.createProduct).toHaveBeenCalledTimes(1);
    expect(adminProductsService.mapChapter).toHaveBeenCalledTimes(2);
    expect(page.mappingFailures).toEqual([]);
    expect(page.message).toContain('all inclusions were saved');
  });

  it('lists active product price, inclusions, and duration using the product response', () => {
    productService.getProducts.mockReturnValue(of([{
      ...product(77, 'ANNUAL_PASS', 365),
      chapters: [{ id: 1000, title: 'Algebra', chapterNumber: 1, description: null, free: false, subjectId: 100 }]
    }]));
    const fixture = render();
    const content = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(content).toContain('Product 77');
    expect(content).toContain('ANNUAL_PASS');
    expect(content).toContain('365 days');
    expect(content).toContain('₹12.34');
    expect(content).toContain('1 chapter: 1 Algebra');
  });
});