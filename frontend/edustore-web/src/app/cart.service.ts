import { Injectable } from '@angular/core';
import { BehaviorSubject } from 'rxjs';
import { Product } from './product.model';

export type CartAddResult = 'added' | 'duplicate' | 'overlap' | 'invalid' | 'limit';

@Injectable({ providedIn: 'root' })
export class CartService {
  private readonly itemsSubject = new BehaviorSubject<Product[]>([]);
  readonly items$ = this.itemsSubject.asObservable();

  get items(): Product[] {
    return this.itemsSubject.value;
  }

  get count(): number {
    return this.items.length;
  }

  add(product: Product): CartAddResult {
    if (!product || !Number.isSafeInteger(product.id) || product.id <= 0 || !product.chapters?.length) {
      return 'invalid';
    }

    if (this.items.some(item => item.id === product.id)) {
      return 'duplicate';
    }

    if (this.items.length >= 20) {
      return 'limit';
    }

    const newChapterIds = new Set(product.chapters.map(chapter => chapter.id));
    if (this.items.some(item => item.chapters.some(chapter => newChapterIds.has(chapter.id)))) {
      return 'overlap';
    }

    this.itemsSubject.next([...this.items, product]);
    return 'added';
  }

  remove(productId: number): void {
    this.itemsSubject.next(this.items.filter(item => item.id !== productId));
  }

  clear(): void {
    this.itemsSubject.next([]);
  }
}