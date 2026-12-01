import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

export interface AdminBoard {
  id: number;
  name: string;
  code: string;
  description: string | null;
  active: boolean;
}

export interface AdminClass {
  id: number;
  name: string;
  classNumber: number;
  boardId: number;
  active: boolean;
}

export interface AdminSubject {
  id: number;
  name: string;
  code: string;
  description: string | null;
  classId: number;
  active: boolean;
}

export interface AdminChapter {
  id: number;
  title: string;
  chapterNumber: number;
  description: string | null;
  subjectId: number;
  free: boolean;
  active: boolean;
  hasPdf: boolean;
}

export interface BoardWrite {
  name: string;
  code: string;
  description: string;
  active: boolean;
}

export interface ClassWrite {
  boardId: number;
  name: string;
  classNumber: number;
  active: boolean;
}

export interface SubjectWrite {
  classId: number;
  name: string;
  code: string;
  description: string;
  active: boolean;
}

export interface ChapterWrite {
  subjectId: number;
  title: string;
  chapterNumber: number;
  description: string;
  active: boolean;
}

@Injectable({ providedIn: 'root' })
export class AdminCatalogService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/v1/admin/catalog';

  getBoards(): Observable<AdminBoard[]> {
    return this.http.get<AdminBoard[]>(`${this.baseUrl}/boards`);
  }

  getClasses(): Observable<AdminClass[]> {
    return this.http.get<AdminClass[]>(`${this.baseUrl}/classes`);
  }

  getSubjects(): Observable<AdminSubject[]> {
    return this.http.get<AdminSubject[]>(`${this.baseUrl}/subjects`);
  }

  getChapters(): Observable<AdminChapter[]> {
    return this.http.get<AdminChapter[]>(`${this.baseUrl}/chapters`);
  }

  saveBoard(id: number | null, request: BoardWrite): Observable<AdminBoard> {
    return id === null
      ? this.http.post<AdminBoard>(`${this.baseUrl}/boards`, request)
      : this.http.put<AdminBoard>(`${this.baseUrl}/boards/${id}`, request);
  }

  deleteBoard(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/boards/${id}`);
  }

  saveClass(id: number | null, request: ClassWrite): Observable<AdminClass> {
    return id === null
      ? this.http.post<AdminClass>(`${this.baseUrl}/classes`, request)
      : this.http.put<AdminClass>(`${this.baseUrl}/classes/${id}`, request);
  }

  deleteClass(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/classes/${id}`);
  }

  saveSubject(id: number | null, request: SubjectWrite): Observable<AdminSubject> {
    return id === null
      ? this.http.post<AdminSubject>(`${this.baseUrl}/subjects`, request)
      : this.http.put<AdminSubject>(`${this.baseUrl}/subjects/${id}`, request);
  }

  deleteSubject(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/subjects/${id}`);
  }

  saveChapter(id: number | null, request: ChapterWrite): Observable<AdminChapter> {
    return id === null
      ? this.http.post<AdminChapter>(`${this.baseUrl}/chapters`, request)
      : this.http.put<AdminChapter>(`${this.baseUrl}/chapters/${id}`, request);
  }

  deleteChapter(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/chapters/${id}`);
  }
}