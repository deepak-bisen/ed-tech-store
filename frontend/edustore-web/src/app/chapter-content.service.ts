import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class ChapterContentService {
  private readonly http = inject(HttpClient);

  getContent(chapterId: number): Observable<Blob> {
    return this.http.get(`/api/v1/chapters/${chapterId}/content`, { responseType: 'blob' });
  }
}