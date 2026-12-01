import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Observable, of, Subject, throwError } from 'rxjs';
import { AuthService } from './auth.service';
import { CatalogBoard, CatalogChapter, CatalogClass, CatalogSearchResult, CatalogService, CatalogSubject } from './catalog.service';
import { Product } from './product.model';
import { ProductService } from './product.service';
import { HomePage } from './app';

describe('HomePage catalogue browsing', () => {
  const board: CatalogBoard = { id: 1, name: 'Board', code: 'BRD', description: null };
  const secondBoard: CatalogBoard = { id: 5, name: 'Second Board', code: 'BRD2', description: null };
  const schoolClass: CatalogClass = { id: 2, name: 'Class 10', classNumber: 10, boardId: 1 };
  const secondClass: CatalogClass = { id: 6, name: 'Class 9', classNumber: 9, boardId: 5 };
  const subject: CatalogSubject = { id: 3, name: 'Mathematics', code: 'MATH', description: null, classId: 2 };
  const secondSubject: CatalogSubject = { id: 7, name: 'Science', code: 'SCI', description: null, classId: 6 };
  const chapter: CatalogChapter = {
    id: 4, title: 'Algebra', chapterNumber: 1, description: null, free: true, subjectId: 3
  };
  const product: Product = {
    id: 20,
    title: 'Mathematics Pack',
    description: 'Study notes',
    productType: 'SUBJECT',
    pricePaise: 14900,
    accessDays: null,
    chapters: [{ id: 4, title: 'Algebra', chapterNumber: 1, description: null, free: true, subjectId: 3 }]
  };
  const secondProduct: Product = {
    ...product,
    id: 21,
    title: 'Science Pack',
    chapters: [{ id: 8, title: 'Matter', chapterNumber: 1, description: null, free: true, subjectId: 7 }]
  };
  const requestedIds: { board?: number; class?: number; subject?: number } = {};
  let catalog: {
    getBoards: () => Observable<CatalogBoard[]>;
    getClasses: (id: number) => Observable<CatalogClass[]>;
    getSubjects: (id: number) => Observable<CatalogSubject[]>;
    getChapters: (id: number) => Observable<CatalogChapter[]>;
    searchCatalog: (query: string) => Observable<CatalogSearchResult[]>;
  };
  let productApi: { getProducts: () => Observable<Product[]> };

  beforeEach(async () => {
    delete requestedIds.board;
    delete requestedIds.class;
    delete requestedIds.subject;
    catalog = {
      getBoards: () => of([board]),
      getClasses: id => { requestedIds.board = id; return of([schoolClass]); },
      getSubjects: id => { requestedIds.class = id; return of([subject]); },
      getChapters: id => { requestedIds.subject = id; return of([chapter]); },
      searchCatalog: () => of([])
    };
    productApi = { getProducts: () => of([product]) };
    await TestBed.configureTestingModule({
      imports: [HomePage],
      providers: [
        provideRouter([]),
        { provide: AuthService, useValue: { isAuthenticated: () => false, logout: () => undefined } },
        { provide: CatalogService, useValue: catalog },
        { provide: ProductService, useValue: productApi }
      ]
    }).compileComponents();
  });

  it('loads boards from the API and selection loads classes, subjects, and chapters', () => {
    const fixture = TestBed.createComponent(HomePage);
    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Board');

    (fixture.nativeElement as HTMLElement).querySelectorAll<HTMLButtonElement>('.board-chip')[0].click();
    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Class 10');
    expect(requestedIds.board).toBe(board.id);

    (fixture.nativeElement as HTMLElement).querySelectorAll<HTMLButtonElement>('.board-chip')[1].click();
    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Mathematics');
    expect(requestedIds.class).toBe(schoolClass.id);

    (fixture.nativeElement as HTMLElement).querySelectorAll<HTMLButtonElement>('.board-chip')[2].click();
    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Algebra');
    expect(requestedIds.subject).toBe(subject.id);
    expect((fixture.nativeElement as HTMLElement).querySelector('a.chapter-open')?.getAttribute('href'))
      .toBe('/reader/4');
  });

  it('searches by name and opens a result at its catalogue level', async () => {
    const result: CatalogSearchResult = {
      kind: 'chapter', id: chapter.id, name: chapter.title,
      breadcrumb: 'Board › Class 10 › Mathematics › Algebra', board,
      classes: [schoolClass], schoolClass, subjects: [subject], subject, chapters: [chapter], chapter
    };
    catalog.searchCatalog = query => query === 'alg' ? of([result]) : of([]);
    const fixture = TestBed.createComponent(HomePage);
    fixture.detectChanges();
    const searchInput = (fixture.nativeElement as HTMLElement).querySelector<HTMLInputElement>('.hero-search input')!;
    searchInput.value = 'alg';
    searchInput.dispatchEvent(new Event('input'));
    await fixture.whenStable();
    fixture.detectChanges();
    (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('.search-button')!.click();
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Board › Class 10 › Mathematics › Algebra');
    (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('.catalog-search-result')!.click();
    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Chapters · Mathematics');
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Algebra');
  });

  it('links matching subject products to their product details route', () => {
    const fixture = TestBed.createComponent(HomePage);
    fixture.detectChanges();
    (fixture.nativeElement as HTMLElement).querySelectorAll<HTMLButtonElement>('.board-chip')[0].click();
    fixture.detectChanges();
    (fixture.nativeElement as HTMLElement).querySelectorAll<HTMLButtonElement>('.board-chip')[1].click();
    fixture.detectChanges();
    (fixture.nativeElement as HTMLElement).querySelectorAll<HTMLButtonElement>('.board-chip')[2].click();
    fixture.detectChanges();

    const productLink = (fixture.nativeElement as HTMLElement).querySelector<HTMLAnchorElement>('.subject-product-card');
    expect(productLink?.getAttribute('href')).toBe('/products/20');
    expect(productLink?.textContent).toContain('Mathematics Pack');
  });

  it('shows a loading state while the boards request is pending', () => {
    const response = new Subject<CatalogBoard[]>();
    catalog.getBoards = () => response.asObservable();
    const fixture = TestBed.createComponent(HomePage);
    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Loading catalogue');
  });

  it('shows an empty state when the API returns no active boards', () => {
    catalog.getBoards = () => of([]);
    const fixture = TestBed.createComponent(HomePage);
    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('No active boards are available yet');
  });

  it('shows catalogue errors when a request fails', () => {
    catalog.getBoards = () => throwError(() => new Error('unavailable'));
    const fixture = TestBed.createComponent(HomePage);
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Could not load the catalogue');
  });

  it('keeps only the latest board selection when class requests resolve out of order', () => {
    const firstResponse = new Subject<CatalogClass[]>();
    const secondResponse = new Subject<CatalogClass[]>();
    catalog.getClasses = id => id === board.id ? firstResponse : secondResponse;
    const fixture = TestBed.createComponent(HomePage);
    fixture.detectChanges();
    const page = fixture.componentInstance;

    page.selectBoard(board);
    page.selectBoard(secondBoard);
    secondResponse.next([secondClass]);
    firstResponse.next([schoolClass]);

    expect(page.selectedBoard).toBe(secondBoard);
    expect(page.classes).toEqual([secondClass]);
    expect(page.loading).toBe(false);
  });

  it('keeps only the latest class selection when subject requests resolve out of order', () => {
    const firstResponse = new Subject<CatalogSubject[]>();
    const secondResponse = new Subject<CatalogSubject[]>();
    catalog.getSubjects = id => id === schoolClass.id ? firstResponse : secondResponse;
    const fixture = TestBed.createComponent(HomePage);
    fixture.detectChanges();
    const page = fixture.componentInstance;

    page.selectClass(schoolClass);
    page.selectClass({ ...schoolClass, id: 8, name: 'Class 9' });
    secondResponse.next([secondSubject]);
    firstResponse.next([subject]);

    expect(page.subjects).toEqual([secondSubject]);
    expect(page.loading).toBe(false);
  });

  it('keeps only the latest subject selection when chapter requests resolve out of order', () => {
    const firstResponse = new Subject<CatalogChapter[]>();
    const secondResponse = new Subject<CatalogChapter[]>();
    catalog.getChapters = id => id === subject.id ? firstResponse : secondResponse;
    const fixture = TestBed.createComponent(HomePage);
    fixture.detectChanges();
    const page = fixture.componentInstance;

    page.selectSubject(subject);
    page.selectSubject(secondSubject);
    secondResponse.next([{ ...chapter, id: 8, title: 'Matter' }]);
    firstResponse.next([chapter]);

    expect(page.chapters.map(item => item.title)).toEqual(['Matter']);
    expect(page.loading).toBe(false);
  });

  it('invalidates pending chapter and product requests when navigating back by breadcrumb', () => {
    const chapterResponse = new Subject<CatalogChapter[]>();
    const productResponse = new Subject<Product[]>();
    catalog.getChapters = () => chapterResponse;
    productApi.getProducts = () => productResponse;
    const fixture = TestBed.createComponent(HomePage);
    fixture.detectChanges();
    const page = fixture.componentInstance;

    page.selectSubject(subject);
    page.backToSubjects();
    chapterResponse.next([chapter]);
    productResponse.next([product]);

    expect(page.selectedSubject).toBeNull();
    expect(page.chapters).toEqual([]);
    expect(page.subjectProducts).toEqual([]);
    expect(page.loading).toBe(false);
    expect(page.productsLoading).toBe(false);
  });

  it('ignores a product response started before opening a search result', () => {
    const oldResponse = new Subject<Product[]>();
    const selectedResponse = new Subject<Product[]>();
    let request = 0;
    productApi.getProducts = () => (++request === 1 ? oldResponse : selectedResponse);
    const fixture = TestBed.createComponent(HomePage);
    fixture.detectChanges();
    const page = fixture.componentInstance;
    const result: CatalogSearchResult = {
      kind: 'subject', id: secondSubject.id, name: secondSubject.name,
      breadcrumb: 'Board B › Class 9 › Science', board: secondBoard,
      classes: [secondClass], schoolClass: secondClass, subjects: [secondSubject],
      subject: secondSubject, chapters: []
    };

    page.selectSubject(subject);
    page.openSearchResult(result);
    selectedResponse.next([secondProduct]);
    oldResponse.next([product]);

    expect(page.selectedSubject).toBe(secondSubject);
    expect(page.subjectProducts).toEqual([secondProduct]);
  });

  it('ignores subject product responses for a superseded subject', () => {
    const firstResponse = new Subject<Product[]>();
    const secondResponse = new Subject<Product[]>();
    let request = 0;
    productApi.getProducts = () => (++request === 1 ? firstResponse : secondResponse);
    const fixture = TestBed.createComponent(HomePage);
    fixture.detectChanges();
    const page = fixture.componentInstance;

    page.selectSubject(subject);
    page.selectSubject(secondSubject);
    secondResponse.next([secondProduct]);
    firstResponse.next([product]);

    expect(page.selectedSubject).toBe(secondSubject);
    expect(page.subjectProducts).toEqual([secondProduct]);
    expect(page.productsLoading).toBe(false);
  });

  it('keeps the submitted search term in the result heading while the input changes', () => {
    const response = new Subject<CatalogSearchResult[]>();
    catalog.searchCatalog = () => response;
    const fixture = TestBed.createComponent(HomePage);
    fixture.detectChanges();
    const page = fixture.componentInstance;

    page.searchQuery = 'algebra';
    page.search();
    page.searchQuery = 'biology';
    response.next([]);
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Search results for “algebra”');
  });

  it('retries a failed board load from the visible recovery action', () => {
    let boardLoadCount = 0;
    catalog.getBoards = () => ++boardLoadCount === 1
      ? throwError(() => new Error('unavailable'))
      : of([board]);
    const fixture = TestBed.createComponent(HomePage);
    fixture.detectChanges();
    const retry = (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('.catalog-retry');

    expect(retry).not.toBeNull();
    retry?.click();
    fixture.detectChanges();

    expect(boardLoadCount).toBe(2);
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Board');
    expect((fixture.nativeElement as HTMLElement).textContent).not.toContain('Could not load the catalogue');
  });

  it('retries the currently selected catalogue level after a recoverable error', () => {
    let classLoadCount = 0;
    catalog.getClasses = () => ++classLoadCount === 1
      ? throwError(() => new Error('unavailable'))
      : of([schoolClass]);
    const fixture = TestBed.createComponent(HomePage);
    fixture.detectChanges();
    const page = fixture.componentInstance;
    page.selectBoard(board);
    fixture.detectChanges();
    expect(page.catalogError).toContain('Could not load this catalogue level');
    const retry = (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('.catalog-retry');

    expect(retry).not.toBeNull();
    retry?.click();
    fixture.detectChanges();

    expect(classLoadCount).toBe(2);
    expect(page.classes).toEqual([schoolClass]);
    expect(page.catalogError).toBe('');
  });

  it('retries a failed subject product read without retrying a mutation', () => {
    let productLoadCount = 0;
    productApi.getProducts = () => ++productLoadCount === 1
      ? throwError(() => new Error('unavailable'))
      : of([product]);
    const fixture = TestBed.createComponent(HomePage);
    fixture.detectChanges();
    const page = fixture.componentInstance;

    page.selectSubject(subject);
    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Could not load products for this subject.');
    const retry = (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('.products-retry');

    expect(retry).not.toBeNull();
    retry?.click();
    fixture.detectChanges();

    expect(productLoadCount).toBe(2);
    expect(page.subjectProducts).toEqual([product]);
    expect(page.productsError).toBe('');
  });
});