import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { LibraryItem } from './library.model';

@Injectable({ providedIn: 'root' })
export class LibraryService {
  private readonly http = inject(HttpClient);

  getLibrary(): Observable<LibraryItem[]> {
    return this.http.get<LibraryItem[]>('/api/v1/library');
  }
}