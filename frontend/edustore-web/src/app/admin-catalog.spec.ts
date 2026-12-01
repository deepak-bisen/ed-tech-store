import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Subject, of, throwError } from 'rxjs';
import { vi } from 'vitest';
import { AdminCatalogPage } from './admin-catalog';
import { AdminCatalogService, AdminChapter } from './admin-catalog.service';

describe('AdminCatalogPage', () => {
  let service: {
    getBoards: ReturnType<typeof vi.fn>;
    getClasses: ReturnType<typeof vi.fn>;
    getSubjects: ReturnType<typeof vi.fn>;
    getChapters: ReturnType<typeof vi.fn>;
    deleteBoard: ReturnType<typeof vi.fn>;
    deleteClass: ReturnType<typeof vi.fn>;
    deleteSubject: ReturnType<typeof vi.fn>;
    deleteChapter: ReturnType<typeof vi.fn>;
  };

  beforeEach(async () => {
    service = {
      getBoards: vi.fn().mockReturnValue(of([{ id: 1, name: 'Board', code: 'B', description: null, active: true }])),
      getClasses: vi.fn().mockReturnValue(of([{ id: 2, name: 'Class 10', classNumber: 10, boardId: 1, active: true }])),
      getSubjects: vi.fn().mockReturnValue(of([{ id: 3, name: 'Math', code: 'MATH', description: null, classId: 2, active: true }])),
      getChapters: vi.fn().mockReturnValue(of([{
        id: 4, title: 'Algebra', chapterNumber: 1, description: null, subjectId: 3,
        free: false, active: true, hasPdf: true
      }])),
      deleteBoard: vi.fn().mockReturnValue(of(undefined)),
      deleteClass: vi.fn().mockReturnValue(of(undefined)),
      deleteSubject: vi.fn().mockReturnValue(of(undefined)),
      deleteChapter: vi.fn().mockReturnValue(of(undefined))
    };
    await TestBed.configureTestingModule({
      imports: [AdminCatalogPage],
      providers: [
        provideRouter([]),
        { provide: AdminCatalogService, useValue: service }
      ]
    }).compileComponents();
  });

  it('displays CRUD sections and chapter access/PDF state', () => {
    const fixture = TestBed.createComponent(AdminCatalogPage);
    fixture.detectChanges();
    const content = (fixture.nativeElement as HTMLElement).textContent;

    expect(content).toContain('Boards');
    expect(content).toContain('Classes');
    expect(content).toContain('Subjects');
    expect(content).toContain('Chapters');
    expect(content).toContain('Locked · PDF uploaded');
    expect(content).toContain('PDF / access');
  });

  it('shows required-field feedback before attempting an incomplete chapter save', () => {
    const fixture = TestBed.createComponent(AdminCatalogPage);
    fixture.componentInstance.saveChapter();
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Choose a subject and enter a chapter title and number.');
  });

  it('retries the initial catalogue read after a recoverable failure', () => {
    const getBoards = vi.spyOn(service, 'getBoards')
      .mockReturnValueOnce(throwError(() => new Error('unavailable')))
      .mockReturnValueOnce(of([{ id: 1, name: 'Board', code: 'B', description: null, active: true }]));
    const fixture = TestBed.createComponent(AdminCatalogPage);
    fixture.detectChanges();
    const retry = (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('.catalog-retry');

    expect(retry).not.toBeNull();
    retry?.click();
    fixture.detectChanges();

    expect(getBoards).toHaveBeenCalledTimes(2);
    expect(fixture.componentInstance.loading).toBe(false);
    expect(fixture.componentInstance.boards).toHaveLength(1);
    expect((fixture.nativeElement as HTMLElement).textContent).not.toContain('Could not load catalogue records.');
  });

  it('blocks duplicate delete submissions and refreshes the catalogue once after success', () => {
    const response = new Subject<void>();
    service.deleteChapter.mockReturnValue(response);
    const getBoards = vi.spyOn(service, 'getBoards');
    const fixture = TestBed.createComponent(AdminCatalogPage);
    fixture.detectChanges();
    const chapter: AdminChapter = {
      id: 4, title: 'Algebra', chapterNumber: 1, description: null, subjectId: 3,
      free: false, active: true, hasPdf: true
    };
    const deleteButton = (fixture.nativeElement as HTMLElement).querySelectorAll<HTMLButtonElement>('.catalog-delete')[3];

    deleteButton.click();
    fixture.detectChanges();
    fixture.componentInstance.deleteChapter(chapter);

    expect(service.deleteChapter).toHaveBeenCalledTimes(1);
    expect(fixture.componentInstance.deleting).toBe(true);
    expect(Array.from((fixture.nativeElement as HTMLElement).querySelectorAll<HTMLButtonElement>('.catalog-delete'))
      .every(button => button.disabled)).toBe(true);

    response.next();
    response.complete();
    fixture.detectChanges(false);

    expect(fixture.componentInstance.deleting).toBe(false);
    expect(getBoards).toHaveBeenCalledTimes(2);
    expect(fixture.componentInstance.message).toBe('Chapter deleted.');
  });

  it('clears the delete guard after failure and permits a deliberate retry', () => {
    service.deleteChapter
      .mockReturnValueOnce(throwError(() => new Error('conflict')))
      .mockReturnValueOnce(of(undefined));
    const fixture = TestBed.createComponent(AdminCatalogPage);
    fixture.detectChanges();
    const deleteButton = (fixture.nativeElement as HTMLElement).querySelectorAll<HTMLButtonElement>('.catalog-delete')[3];

    deleteButton.click();
    fixture.detectChanges();
    expect(fixture.componentInstance.deleting).toBe(false);
    expect(deleteButton.disabled).toBe(false);

    deleteButton.click();
    fixture.detectChanges();

    expect(service.deleteChapter).toHaveBeenCalledTimes(2);
    expect(fixture.componentInstance.deleting).toBe(false);
    expect(fixture.componentInstance.message).toBe('Chapter deleted.');
  });
});