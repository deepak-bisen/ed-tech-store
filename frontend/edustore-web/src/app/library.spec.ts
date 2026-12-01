import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Observable, of, throwError } from 'rxjs';
import { LibraryItem } from './library.model';
import { LibraryService } from './library.service';
import { MyLibraryPage } from './library';

describe('MyLibraryPage', () => {
  let items: LibraryItem[];
  let service: { getLibrary: () => Observable<LibraryItem[]> };

  beforeEach(async () => {
    items = [];
    service = { getLibrary: () => of(items) };
    await TestBed.configureTestingModule({
      imports: [MyLibraryPage],
      providers: [
        provideRouter([]),
        { provide: LibraryService, useValue: service }
      ]
    }).compileComponents();
  });

  it('shows a useful empty state when the library has no items', () => {
    const fixture = TestBed.createComponent(MyLibraryPage);
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Your library is waiting for you');
  });

  it('retries a failed library read and clears the error after success', () => {
    let requestCount = 0;
    service.getLibrary = () => ++requestCount === 1
      ? throwError(() => new Error('unavailable'))
      : of([libraryItem()]);
    const fixture = TestBed.createComponent(MyLibraryPage);
    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('We couldn’t load your library');
    const retry = (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('.library-retry');

    expect(retry).not.toBeNull();
    retry?.click();
    fixture.detectChanges();

    expect(requestCount).toBe(2);
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Algebra');
    expect((fixture.nativeElement as HTMLElement).textContent).not.toContain('We couldn’t load your library');
  });

  it('labels lifetime content and explains that access does not expire', () => {
    items = [libraryItem({ accessType: 'LIFETIME', status: 'LIFETIME', expiresAt: null })];
    const fixture = TestBed.createComponent(MyLibraryPage);
    fixture.detectChanges();
    const content = (fixture.nativeElement as HTMLElement).textContent;

    expect(content).toContain('Lifetime Access');
    expect(content).toContain('Access does not expire');
  });

  it('shows active pass expiry and expired state distinctly', () => {
    items = [
      libraryItem({ entitlementId: 1, expiresAt: '2030-12-31T12:00:00', status: 'ACTIVE' }),
      libraryItem({ entitlementId: 2, expiresAt: '2020-12-31T12:00:00', status: 'EXPIRED', accessible: false })
    ];
    const fixture = TestBed.createComponent(MyLibraryPage);
    fixture.detectChanges();
    const content = (fixture.nativeElement as HTMLElement).textContent;

    expect(content).toContain('Active Pass');
    expect(content).toContain('Access until');
    expect(content).toContain('2030');
    expect(content).toContain('Expired on');
  });
});

function libraryItem(overrides: Partial<LibraryItem> = {}): LibraryItem {
  return {
    entitlementId: 1,
    chapterId: 10,
    chapterTitle: 'Algebra',
    chapterNumber: 1,
    subjectId: 20,
    subjectName: 'Mathematics',
    classId: 30,
    className: 'Class 10',
    classNumber: 10,
    boardId: 40,
    boardName: 'CBSE',
    productTitle: 'Chapter pack',
    grantType: 'MONTHLY_PASS',
    accessType: 'TIME_LIMITED',
    status: 'ACTIVE',
    accessible: true,
    grantedAt: '2026-01-01T10:00:00',
    expiresAt: '2030-12-31T12:00:00',
    ...overrides
  };
}