import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Subject, of, throwError } from 'rxjs';
import { vi } from 'vitest';
import { AdminChapterPdfPage } from './admin-chapter-pdf';
import {
  AdminChapterService,
  BoardOption,
  ChapterOption,
  ClassOption,
  SubjectOption
} from './admin-chapter.service';

describe('AdminChapterPdfPage catalogue loading', () => {
  const firstBoard: BoardOption = { id: 1, name: 'Board A' };
  const secondBoard: BoardOption = { id: 2, name: 'Board B' };
  const firstClass: ClassOption = { id: 10, name: 'Class 10' };
  const secondClass: ClassOption = { id: 11, name: 'Class 9' };
  const firstSubject: SubjectOption = { id: 20, name: 'Maths' };
  const secondSubject: SubjectOption = { id: 21, name: 'Science' };
  const firstChapter: ChapterOption = { id: 30, title: 'Algebra', chapterNumber: 1, free: false };
  const secondChapter: ChapterOption = { id: 31, title: 'Matter', chapterNumber: 1, free: true };

  let adminChapterService: {
    getBoards: ReturnType<typeof vi.fn>;
    getClasses: ReturnType<typeof vi.fn>;
    getSubjects: ReturnType<typeof vi.fn>;
    getChapters: ReturnType<typeof vi.fn>;
    updateChapter: ReturnType<typeof vi.fn>;
  };

  beforeEach(async () => {
    adminChapterService = {
      getBoards: vi.fn().mockReturnValue(of([firstBoard, secondBoard])),
      getClasses: vi.fn().mockReturnValue(of([firstClass, secondClass])),
      getSubjects: vi.fn().mockReturnValue(of([firstSubject, secondSubject])),
      getChapters: vi.fn().mockReturnValue(of([firstChapter, secondChapter])),
      updateChapter: vi.fn().mockReturnValue(of({
        chapterId: firstChapter.id,
        chapterTitle: firstChapter.title,
        free: firstChapter.free,
        hasPdf: true,
        pdfUploaded: true
      }))
    };

    await TestBed.configureTestingModule({
      imports: [AdminChapterPdfPage],
      providers: [
        provideRouter([]),
        { provide: AdminChapterService, useValue: adminChapterService }
      ]
    }).compileComponents();
  });

  function render(): ComponentFixture<AdminChapterPdfPage> {
    const fixture = TestBed.createComponent(AdminChapterPdfPage);
    fixture.detectChanges();
    return fixture;
  }

  it('ignores a class response from a board that is no longer selected', () => {
    const firstResponse = new Subject<ClassOption[]>();
    const secondResponse = new Subject<ClassOption[]>();
    adminChapterService.getClasses.mockImplementation((id: number) => id === firstBoard.id
      ? firstResponse
      : secondResponse);
    const fixture = render();
    const page = fixture.componentInstance;

    page.selectedBoardId = String(firstBoard.id);
    page.onBoardChange();
    page.selectedBoardId = String(secondBoard.id);
    page.onBoardChange();
    secondResponse.next([secondClass]);
    firstResponse.next([firstClass]);

    expect(page.classes).toEqual([secondClass]);
  });

  it('ignores subject responses from a class that is no longer selected', () => {
    const firstResponse = new Subject<SubjectOption[]>();
    const secondResponse = new Subject<SubjectOption[]>();
    adminChapterService.getSubjects.mockImplementation((id: number) => id === firstClass.id
      ? firstResponse
      : secondResponse);
    const fixture = render();
    const page = fixture.componentInstance;

    page.selectedClassId = String(firstClass.id);
    page.onClassChange();
    page.selectedClassId = String(secondClass.id);
    page.onClassChange();
    secondResponse.next([secondSubject]);
    firstResponse.next([firstSubject]);

    expect(page.subjects).toEqual([secondSubject]);
  });

  it('ignores chapter responses from a subject that is no longer selected', () => {
    const firstResponse = new Subject<ChapterOption[]>();
    const secondResponse = new Subject<ChapterOption[]>();
    adminChapterService.getChapters.mockImplementation((id: number) => id === firstSubject.id
      ? firstResponse
      : secondResponse);
    const fixture = render();
    const page = fixture.componentInstance;

    page.selectedSubjectId = String(firstSubject.id);
    page.onSubjectChange();
    page.selectedSubjectId = String(secondSubject.id);
    page.onSubjectChange();
    secondResponse.next([secondChapter]);
    firstResponse.next([firstChapter]);

    expect(page.chapters).toEqual([secondChapter]);
  });

  it('retries initial board loading after a recoverable error', () => {
    adminChapterService.getBoards
      .mockReturnValueOnce(throwError(() => new Error('unavailable')))
      .mockReturnValueOnce(of([firstBoard]));
    const fixture = render();
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Could not load the catalogue');
    const retry = (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('.retry-boards');

    expect(retry).not.toBeNull();
    retry?.click();
    fixture.detectChanges();

    expect(adminChapterService.getBoards).toHaveBeenCalledTimes(2);
    expect((fixture.nativeElement as HTMLElement).textContent).not.toContain('Could not load the catalogue');
  });

  it('shows an empty state without a loader when no boards are returned', () => {
    adminChapterService.getBoards.mockReturnValue(of([]));
    const fixture = render();

    expect(fixture.componentInstance.loading).toBe(false);
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('No active boards are available yet.');
    expect((fixture.nativeElement as HTMLElement).textContent).not.toContain('Loading catalogue');
  });

  it('retries a failed dependent class load without retaining the error', () => {
    adminChapterService.getClasses
      .mockReturnValueOnce(throwError(() => new Error('unavailable')))
      .mockReturnValueOnce(of([firstClass]));
    const fixture = render();
    const boardSelect = (fixture.nativeElement as HTMLElement).querySelector<HTMLSelectElement>('#board')!;
    boardSelect.value = String(firstBoard.id);
    boardSelect.dispatchEvent(new Event('change'));
    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Could not load classes for this board.');
    const retry = (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('.retry-classes');

    expect(retry).not.toBeNull();
    retry?.click();
    fixture.detectChanges();

    expect(adminChapterService.getClasses).toHaveBeenCalledTimes(2);
    expect(fixture.componentInstance.classes).toEqual([firstClass]);
    expect((fixture.nativeElement as HTMLElement).textContent).not.toContain('Could not load classes for this board.');
  });
});