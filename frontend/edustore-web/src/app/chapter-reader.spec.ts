import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, provideRouter } from '@angular/router';
import { Observable, of, throwError } from 'rxjs';
import { ChapterContentService } from './chapter-content.service';
import { ChapterReaderPage } from './chapter-reader';

describe('ChapterReaderPage', () => {
  let response: Observable<Blob>;
  let requestedChapterId: number | undefined;
  let contentRequestCount: number;
  let createObjectUrlDescriptor: PropertyDescriptor | undefined;
  let revokeObjectUrlDescriptor: PropertyDescriptor | undefined;

  beforeEach(async () => {
    response = of(new Blob(['%PDF-1.4'], { type: 'application/pdf' }));
    requestedChapterId = undefined;
    contentRequestCount = 0;
    createObjectUrlDescriptor = Object.getOwnPropertyDescriptor(URL, 'createObjectURL');
    revokeObjectUrlDescriptor = Object.getOwnPropertyDescriptor(URL, 'revokeObjectURL');
    Object.defineProperty(URL, 'createObjectURL', { configurable: true, value: () => 'blob:chapter-notes' });
    Object.defineProperty(URL, 'revokeObjectURL', { configurable: true, value: () => undefined });

    await TestBed.configureTestingModule({
      imports: [ChapterReaderPage],
      providers: [
        provideRouter([]),
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { paramMap: { get: () => '12' } } }
        },
        {
          provide: ChapterContentService,
          useValue: {
            getContent: (chapterId: number) => {
              requestedChapterId = chapterId;
              contentRequestCount++;
              return response;
            }
          }
        }
      ]
    }).compileComponents();
  });

  afterEach(() => {
    restoreUrlMethod('createObjectURL', createObjectUrlDescriptor);
    restoreUrlMethod('revokeObjectURL', revokeObjectUrlDescriptor);
  });

  it('fetches chapter content and displays it in the browser PDF viewer', () => {
    const fixture = TestBed.createComponent(ChapterReaderPage);
    fixture.detectChanges();

    expect(requestedChapterId).toBe(12);
    expect(fixture.nativeElement.querySelector('iframe')).not.toBeNull();
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Chapter notes');
    fixture.destroy();
  });

  it('shows a locked-content state when the backend denies access', () => {
    response = throwError(() => new HttpErrorResponse({ status: 403 }));
    const fixture = TestBed.createComponent(ChapterReaderPage);
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain('This chapter is locked');
    expect((fixture.nativeElement as HTMLElement).querySelector('.reader-retry')).toBeNull();
  });

  it('shows a missing-notes state for a missing chapter or PDF', () => {
    response = throwError(() => new HttpErrorResponse({ status: 404 }));
    const fixture = TestBed.createComponent(ChapterReaderPage);
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Notes are unavailable');
    expect((fixture.nativeElement as HTMLElement).querySelector('.reader-retry')).toBeNull();
  });

  it('retries a recoverable reader failure and displays the PDF after success', () => {
    response = throwError(() => new HttpErrorResponse({ status: 500 }));
    const fixture = TestBed.createComponent(ChapterReaderPage);
    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('We couldn’t load these notes');
    const retry = (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('.reader-retry');
    response = of(new Blob(['%PDF-1.4'], { type: 'application/pdf' }));

    expect(retry).not.toBeNull();
    retry?.click();
    fixture.detectChanges();

    expect(contentRequestCount).toBe(2);
    expect(fixture.nativeElement.querySelector('iframe')).not.toBeNull();
    expect((fixture.nativeElement as HTMLElement).textContent).not.toContain('We couldn’t load these notes');
    fixture.destroy();
  });

  it('does not offer retry for an unauthorized reader response', () => {
    response = throwError(() => new HttpErrorResponse({ status: 401 }));
    const fixture = TestBed.createComponent(ChapterReaderPage);
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Please sign in again');
    expect((fixture.nativeElement as HTMLElement).querySelector('.reader-retry')).toBeNull();
  });
});

function restoreUrlMethod(name: string, descriptor: PropertyDescriptor | undefined): void {
  if (descriptor) {
    Object.defineProperty(URL, name, descriptor);
  } else {
    Reflect.deleteProperty(URL, name);
  }
}