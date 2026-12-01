import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { Observable, Subject, of, throwError } from 'rxjs';
import { AuthService } from './auth.service';
import { CatalogService, CatalogSubjectContext } from './catalog.service';
import { LibraryItem } from './library.model';
import { LibraryService } from './library.service';
import { Product } from './product.model';
import { ProductService } from './product.service';
import { ProductDetailsPage } from './product-details';
import { CartService } from './cart.service';

describe('ProductDetailsPage', () => {
  const product: Product = {
    id: 20,
    title: 'Mathematics Pack',
    description: 'Complete Class 10 mathematics notes.',
    productType: 'SUBJECT',
    pricePaise: 14900,
    accessDays: null,
    chapters: [
      { id: 4, title: 'Algebra', chapterNumber: 1, description: 'Expressions and equations.', free: false, subjectId: 3 },
      { id: 5, title: 'Geometry', chapterNumber: 2, description: null, free: false, subjectId: 3 }
    ]
  };
  const context: CatalogSubjectContext = {
    subjectId: 3,
    subjectName: 'Mathematics',
    className: 'Class 10',
    classNumber: 10,
    boardName: 'CBSE'
  };
  let productResponse: Observable<Product[]>;
  let libraryItems: LibraryItem[];
  let libraryError: boolean;
  let authenticated: boolean;
  let addedProduct: Product | null;
  let cartCount: number;

  beforeEach(async () => {
    productResponse = of([product]);
    libraryItems = [];
    libraryError = false;
    authenticated = true;
    addedProduct = null;
    cartCount = 0;

    await TestBed.configureTestingModule({
      imports: [ProductDetailsPage],
      providers: [
        provideRouter([]),
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { paramMap: convertToParamMap({ productId: '20' }) } }
        },
        { provide: ProductService, useValue: { getProducts: () => productResponse } },
        { provide: CatalogService, useValue: { getSubjectContexts: () => of([context]) } },
        {
          provide: CartService,
          useValue: {
            add: (value: Product) => { addedProduct = value; cartCount++; return 'added'; },
            get count() { return cartCount; }
          }
        },
        {
          provide: LibraryService,
          useValue: { getLibrary: () => libraryError ? throwError(() => new Error('unavailable')) : of(libraryItems) }
        },
        { provide: AuthService, useValue: { isAuthenticated: () => authenticated } }
      ]
    }).compileComponents();
  });

  function createPage(): HTMLElement {
    const fixture = TestBed.createComponent(ProductDetailsPage);
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  function libraryItem(chapterId: number, grantType = 'SUBJECT'): LibraryItem {
    return {
      entitlementId: chapterId,
      chapterId,
      chapterTitle: `Chapter ${chapterId}`,
      chapterNumber: chapterId,
      subjectId: 3,
      subjectName: 'Mathematics',
      classId: 2,
      className: 'Class 10',
      classNumber: 10,
      boardId: 1,
      boardName: 'CBSE',
      productTitle: 'Previously purchased material',
      grantType,
      accessType: 'LIFETIME',
      status: 'LIFETIME',
      accessible: true,
      grantedAt: '2026-01-01T00:00:00',
      expiresAt: null
    };
  }

  it('renders product type, price, description, duration, and catalogue inclusions', () => {
    const page = createPage();

    expect(page.textContent).toContain('Subject');
    expect(page.textContent).toContain('Mathematics Pack');
    expect(page.textContent).toContain('₹149.00');
    expect(page.textContent).toContain('Complete Class 10 mathematics notes.');
    expect(page.textContent).toContain('Lifetime access');
    expect(page.textContent).toContain('Algebra');
    expect(page.textContent).toContain('Mathematics · Class 10 · CBSE');
  });

  it('shows when all included chapters are accessible from the library', () => {
    libraryItems = [libraryItem(4), libraryItem(5)];

    expect(createPage().textContent).toContain('Already accessible');
  });

  it('adds the displayed product to the cart and provides cart navigation', () => {
    const fixture = TestBed.createComponent(ProductDetailsPage);
    fixture.detectChanges();
    const page = fixture.nativeElement as HTMLElement;
    page.querySelector<HTMLButtonElement>('.add-to-cart')!.click();
    fixture.detectChanges();

    expect(addedProduct).toBe(product);
    expect(page.textContent).toContain('Mathematics Pack added to your cart');
    expect(page.querySelector<HTMLAnchorElement>('.cart-link')?.getAttribute('href')).toBe('/cart');
  });

  it('shows a potential subject upgrade for qualifying lifetime chapter grants', () => {
    libraryItems = [libraryItem(4, 'CHAPTER')];

    const page = createPage();
    expect(page.textContent).toContain('Potential subject upgrade');
    expect(page.textContent).toContain('checkout confirms the final amount');
  });

  it('shows a loading state while the product list is pending', () => {
    const response = new Subject<Product[]>();
    productResponse = response.asObservable();
    const fixture = TestBed.createComponent(ProductDetailsPage);
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Loading product details');
    response.next([product]);
    fixture.detectChanges();
  });

  it('shows an empty state when the requested product is not in the active product list', () => {
    productResponse = of([]);

    expect(createPage().textContent).toContain('Product not found');
  });

  it('shows an error state when product loading fails', () => {
    productResponse = throwError(() => new Error('unavailable'));

    expect(createPage().textContent).toContain('Product details could not be loaded');
  });

  it('does not claim ownership if the library cannot be checked', () => {
    libraryError = true;

    const page = createPage();
    expect(page.textContent).toContain('Access status unavailable');
    expect(page.textContent).toContain('could not check your library');
  });

  it('shows the backend monthly expiry even when accessDays contains a different configured value', () => {
    productResponse = of([{ ...product, productType: 'MONTHLY_PASS', accessDays: 45 }]);

    const text = createPage().textContent ?? '';
    expect(text).toContain('Expires 30 days after payment capture');
    expect(text).not.toContain('45 days');
  });

  it('shows the backend annual pass expiry', () => {
    productResponse = of([{ ...product, productType: 'ANNUAL_PASS', accessDays: null }]);

    expect(createPage().textContent).toContain('Expires 365 days after payment capture');
  });
});