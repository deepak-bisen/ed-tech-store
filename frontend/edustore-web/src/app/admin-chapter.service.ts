import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

export interface BoardOption {
  id: number;
  name: string;
}

export interface ClassOption {
  id: number;
  name: string;
}

export interface SubjectOption {
  id: number;
  name: string;
}

export interface ChapterOption {
  id: number;
  title: string;
  chapterNumber: number;
  free: boolean;
}

export interface ChapterPdfUpdateResponse {
  chapterId: number;
  chapterTitle: string;
  free: boolean;
  hasPdf: boolean;
  pdfUploaded: boolean;
}

@Injectable({ providedIn: 'root' })
export class AdminChapterService {
  private readonly http = inject(HttpClient);

  getBoards(): Observable<BoardOption[]> {
    return this.http.get<BoardOption[]>('/api/v1/admin/catalog/boards');
  }

  getClasses(boardId: number): Observable<ClassOption[]> {
    return this.http.get<ClassOption[]>(`/api/v1/admin/catalog/boards/${boardId}/classes`);
  }

  getSubjects(classId: number): Observable<SubjectOption[]> {
    return this.http.get<SubjectOption[]>(`/api/v1/admin/catalog/classes/${classId}/subjects`);
  }

  getChapters(subjectId: number): Observable<ChapterOption[]> {
    return this.http.get<ChapterOption[]>(`/api/v1/admin/catalog/subjects/${subjectId}/chapters`);
  }

  updateChapter(chapterId: number, free: boolean, file: File | null): Observable<ChapterPdfUpdateResponse> {
    const formData = new FormData();
    formData.append('free', String(free));
    if (file) {
      formData.append('file', file);
    }
    return this.http.post<ChapterPdfUpdateResponse>(`/api/v1/admin/chapters/${chapterId}/pdf`, formData);
  }
}