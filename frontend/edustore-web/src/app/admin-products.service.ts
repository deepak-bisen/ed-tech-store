import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Product } from './product.model';

export interface CreateAdminProductRequest {
  title: string;
  description: string | null;
  productType: Product['productType'];
  pricePaise: number;
  accessDays: number | null;
}

@Injectable({ providedIn: 'root' })
export class AdminProductsService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/v1/admin/products';

  createProduct(request: CreateAdminProductRequest): Observable<Product> {
    return this.http.post<Product>(this.baseUrl, request);
  }

  mapChapter(productId: number, chapterId: number): Observable<void> {
    return this.http.post<void>(`${this.baseUrl}/${productId}/chapters`, { chapterId });
  }

  mapSubject(productId: number, subjectId: number): Observable<void> {
    return this.http.post<void>(`${this.baseUrl}/${productId}/subjects`, { subjectId });
  }

  mapClass(productId: number, classId: number): Observable<void> {
    return this.http.post<void>(`${this.baseUrl}/${productId}/classes`, { classId });
  }
}