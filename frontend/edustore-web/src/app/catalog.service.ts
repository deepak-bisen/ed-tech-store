import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, forkJoin, of } from 'rxjs';
import { map, switchMap } from 'rxjs/operators';

export interface CatalogBoard {
  id: number;
  name: string;
  code: string;
  description: string | null;
}

export interface CatalogClass {
  id: number;
  name: string;
  classNumber: number | null;
  boardId: number;
}

export interface CatalogSubject {
  id: number;
  name: string;
  code: string;
  description: string | null;
  classId: number;
}

export interface CatalogSubjectContext {
  subjectId: number;
  subjectName: string;
  className: string;
  classNumber: number | null;
  boardName: string;
}

export interface CatalogChapter {
  id: number;
  title: string;
  chapterNumber: number | null;
  description: string | null;
  free: boolean;
  subjectId: number;
}

export type CatalogSearchKind = 'board' | 'class' | 'subject' | 'chapter';

export interface CatalogSearchResult {
  kind: CatalogSearchKind;
  id: number;
  name: string;
  breadcrumb: string;
  board: CatalogBoard;
  classes: CatalogClass[];
  schoolClass?: CatalogClass;
  subjects: CatalogSubject[];
  subject?: CatalogSubject;
  chapters: CatalogChapter[];
  chapter?: CatalogChapter;
}

interface SubjectNode {
  subject: CatalogSubject;
  chapters: CatalogChapter[];
}

interface ClassNode {
  schoolClass: CatalogClass;
  subjects: SubjectNode[];
}

interface BoardNode {
  board: CatalogBoard;
  classes: ClassNode[];
}

@Injectable({ providedIn: 'root' })
export class CatalogService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/v1/catalog';

  getBoards(): Observable<CatalogBoard[]> {
    return this.http.get<CatalogBoard[]>(`${this.baseUrl}/boards`);
  }

  getClasses(boardId: number): Observable<CatalogClass[]> {
    return this.http.get<CatalogClass[]>(`${this.baseUrl}/boards/${boardId}/classes`);
  }

  getSubjects(classId: number): Observable<CatalogSubject[]> {
    return this.http.get<CatalogSubject[]>(`${this.baseUrl}/classes/${classId}/subjects`);
  }

  getChapters(subjectId: number): Observable<CatalogChapter[]> {
    return this.http.get<CatalogChapter[]>(`${this.baseUrl}/subjects/${subjectId}/chapters`);
  }

  getSubjectContexts(subjectIds: number[]): Observable<CatalogSubjectContext[]> {
    const requestedIds = new Set(subjectIds);
    if (!requestedIds.size) {
      return of([]);
    }

    return this.getBoards().pipe(
      switchMap(boards => this.join(boards.map(board =>
        this.getClasses(board.id).pipe(
          switchMap(classes => this.join(classes.map(schoolClass =>
            this.getSubjects(schoolClass.id).pipe(
              map(subjects => subjects
                .filter(subject => requestedIds.has(subject.id))
                .map(subject => ({
                  subjectId: subject.id,
                  subjectName: subject.name,
                  className: schoolClass.name,
                  classNumber: schoolClass.classNumber,
                  boardName: board.name
                })))
            )
          ))),
          map(contexts => contexts.flat())
        )
      ))),
      map(contexts => contexts.flat())
    );
  }

  searchCatalog(query: string): Observable<CatalogSearchResult[]> {
    const term = query.trim().toLowerCase();
    if (!term) {
      return of([]);
    }

    return this.loadCatalogTree().pipe(map(tree => {
      const results: CatalogSearchResult[] = [];
      const addIfMatching = (
        kind: CatalogSearchKind,
        id: number,
        name: string,
        breadcrumb: string,
        context: Omit<CatalogSearchResult, 'kind' | 'id' | 'name' | 'breadcrumb'>
      ): void => {
        if (name.toLowerCase().includes(term)) {
          results.push({ kind, id, name, breadcrumb, ...context });
        }
      };

      for (const boardNode of tree) {
        const classes = boardNode.classes.map(node => node.schoolClass);
        addIfMatching('board', boardNode.board.id, boardNode.board.name, boardNode.board.name, {
          board: boardNode.board, classes, subjects: [], chapters: []
        });

        for (const classNode of boardNode.classes) {
          const schoolClass = classNode.schoolClass;
          const subjects = classNode.subjects.map(node => node.subject);
          const classPath = `${boardNode.board.name} › ${schoolClass.name}`;
          addIfMatching('class', schoolClass.id, schoolClass.name, classPath, {
            board: boardNode.board, classes, schoolClass, subjects, chapters: []
          });

          for (const subjectNode of classNode.subjects) {
            const subject = subjectNode.subject;
            const chapters = subjectNode.chapters;
            const subjectPath = `${classPath} › ${subject.name}`;
            addIfMatching('subject', subject.id, subject.name, subjectPath, {
              board: boardNode.board, classes, schoolClass, subjects, subject, chapters
            });

            for (const chapter of chapters) {
              addIfMatching('chapter', chapter.id, chapter.title, `${subjectPath} › ${chapter.title}`, {
                board: boardNode.board, classes, schoolClass, subjects, subject, chapters, chapter
              });
            }
          }
        }
      }

      return results;
    }));
  }

  private loadCatalogTree(): Observable<BoardNode[]> {
    return this.getBoards().pipe(
      switchMap(boards => this.join(boards.map(board => this.loadBoardNode(board))))
    );
  }

  private loadBoardNode(board: CatalogBoard): Observable<BoardNode> {
    return this.getClasses(board.id).pipe(
      switchMap(classes => this.join(classes.map(schoolClass => this.loadClassNode(schoolClass)))),
      map(classNodes => ({ board, classes: classNodes }))
    );
  }

  private loadClassNode(schoolClass: CatalogClass): Observable<ClassNode> {
    return this.getSubjects(schoolClass.id).pipe(
      switchMap(subjects => this.join(subjects.map(subject =>
        this.getChapters(subject.id).pipe(map(chapters => ({ subject, chapters })))
      ))),
      map(subjectNodes => ({ schoolClass, subjects: subjectNodes }))
    );
  }

  private join<T>(requests: Observable<T>[]): Observable<T[]> {
    return requests.length ? forkJoin(requests) : of([]);
  }
}