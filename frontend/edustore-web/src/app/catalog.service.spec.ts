import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { CatalogBoard, CatalogChapter, CatalogClass, CatalogSearchResult, CatalogService, CatalogSubject, CatalogSubjectContext } from './catalog.service';

describe('CatalogService', () => {
  let service: CatalogService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(CatalogService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('loads active boards from the public catalogue API', () => {
    let boards: CatalogBoard[] = [];
    service.getBoards().subscribe(result => boards = result);

    http.expectOne('/api/v1/catalog/boards').flush([
      { id: 1, name: 'Board', code: 'BRD', description: null }
    ]);

    expect(boards[0].name).toBe('Board');
  });

  it('searches board, class, subject, and chapter names across the existing hierarchy APIs', () => {
    let results: CatalogSearchResult[] = [];
    service.searchCatalog('alg').subscribe(found => results = found);

    http.expectOne('/api/v1/catalog/boards').flush([board]);
    http.expectOne('/api/v1/catalog/boards/1/classes').flush([schoolClass]);
    http.expectOne('/api/v1/catalog/classes/2/subjects').flush([subject]);
    http.expectOne('/api/v1/catalog/subjects/3/chapters').flush([chapter]);

    expect(results).toHaveLength(1);
    expect(results[0]).toMatchObject({
      kind: 'chapter',
      id: 4,
      name: 'Algebra',
      breadcrumb: 'Board › Class 10 › Mathematics › Algebra',
      board,
      schoolClass,
      subject,
      chapter
    });
  });

  it('returns no search results without making catalogue requests for a blank query', () => {
    let results: unknown;
    service.searchCatalog('  ').subscribe(found => results = found);

    expect(results).toEqual([]);
  });

  it('resolves subject labels from the existing board, class, and subject APIs', () => {
    let contexts: CatalogSubjectContext[] = [];
    service.getSubjectContexts([subject.id]).subscribe(result => contexts = result);

    http.expectOne('/api/v1/catalog/boards').flush([board]);
    http.expectOne('/api/v1/catalog/boards/1/classes').flush([schoolClass]);
    http.expectOne('/api/v1/catalog/classes/2/subjects').flush([subject]);

    expect(contexts).toEqual([{
      subjectId: subject.id,
      subjectName: subject.name,
      className: schoolClass.name,
      classNumber: schoolClass.classNumber,
      boardName: board.name
    }]);
  });
});

const board: CatalogBoard = { id: 1, name: 'Board', code: 'BRD', description: null };
const schoolClass: CatalogClass = { id: 2, name: 'Class 10', classNumber: 10, boardId: 1 };
const subject: CatalogSubject = { id: 3, name: 'Mathematics', code: 'MATH', description: null, classId: 2 };
const chapter: CatalogChapter = {
  id: 4, title: 'Algebra', chapterNumber: 1, description: null, free: true, subjectId: 3
};