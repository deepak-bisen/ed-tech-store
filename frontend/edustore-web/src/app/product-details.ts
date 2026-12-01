import { CommonModule } from '@angular/common';
import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { CatalogService, CatalogSubjectContext } from './catalog.service';
import { AuthService } from './auth.service';
import { LibraryItem } from './library.model';
import { LibraryService } from './library.service';
import { Product, ProductChapter } from './product.model';
import { ProductService } from './product.service';
import { CartService } from './cart.service';

type AccessState = 'available' | 'owned' | 'accessible' | 'partial' | 'upgrade' | 'unavailable';

@Component({
  selector: 'app-product-details',
  standalone: true,
  imports: [CommonModule, MatProgressSpinnerModule, RouterLink],
  templateUrl: './product-details.html',
  styleUrl: './product-details.scss'
})
export class ProductDetailsPage implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly productService = inject(ProductService);
  private readonly catalogService = inject(CatalogService);
  private readonly libraryService = inject(LibraryService);
  private readonly authService = inject(AuthService);
  private readonly cartService = inject(CartService);
  private readonly changeDetector = inject(ChangeDetectorRef);

  product: Product | null = null;
  subjectContexts = new Map<number, CatalogSubjectContext>();
  loading = true;
  hasError = false;
  notFound = false;
  ownershipCheckFailed = false;
  accessState: AccessState = 'available';
  cartFeedback = '';

  get cartCount(): number {
    return this.cartService.count;
  }

  ngOnInit(): void {
    const productId = Number(this.route.snapshot.paramMap.get('productId'));
    if (!Number.isSafeInteger(productId) || productId <= 0) {
      this.loading = false;
      this.notFound = true;
      return;
    }

    this.productService.getProducts().subscribe({
      next: products => {
        this.product = products.find(product => product.id === productId) ?? null;
        if (!this.product) {
          this.notFound = true;
          this.loading = false;
          this.changeDetector.markForCheck();
          return;
        }

        this.loadSubjectContexts(this.product.chapters.map(chapter => chapter.subjectId));
        if (!this.authService.isAuthenticated()) {
          this.loading = false;
          this.changeDetector.markForCheck();
          return;
        }

        this.libraryService.getLibrary().subscribe({
          next: items => {
            this.accessState = this.getAccessState(this.product!, items);
            this.loading = false;
            this.changeDetector.markForCheck();
          },
          error: () => {
            this.ownershipCheckFailed = true;
            this.accessState = 'unavailable';
            this.loading = false;
            this.changeDetector.markForCheck();
          }
        });
      },
      error: () => {
        this.hasError = true;
        this.loading = false;
        this.changeDetector.markForCheck();
      }
    });
  }

  get priceInRupees(): number {
    return (this.product?.pricePaise ?? 0) / 100;
  }

  get productTypeLabel(): string {
    switch (this.product?.productType) {
      case 'CHAPTER': return 'Chapter';
      case 'SUBJECT': return 'Subject';
      case 'BUNDLE': return 'Bundle';
      case 'MONTHLY_PASS': return 'Monthly pass';
      case 'ANNUAL_PASS': return 'Annual pass';
      default: return 'Study material';
    }
  }

  get durationLabel(): string {
    if (this.product?.productType === 'MONTHLY_PASS') {
      return 'Expires 30 days after payment capture';
    }
    if (this.product?.productType === 'ANNUAL_PASS') {
      return 'Expires 365 days after payment capture';
    }
    return 'Lifetime access (does not expire)';
  }

  get accessLabel(): string {
    switch (this.accessState) {
      case 'owned': return 'Already accessible';
      case 'accessible': return 'Content accessible';
      case 'partial': return 'Some content already accessible';
      case 'upgrade': return 'Potential subject upgrade';
      case 'unavailable': return 'Access status unavailable';
      default: return 'Available to purchase';
    }
  }

  get accessMessage(): string {
    if (this.ownershipCheckFailed) {
      return 'We could not check your library. Please sign in again or try later.';
    }
    if (!this.authService.isAuthenticated()) {
      return 'Sign in to check whether any included chapters are already in your library.';
    }
    if (this.accessState === 'owned') {
      return 'All chapters included with this product are currently accessible in your library.';
    }
    if (this.accessState === 'accessible') {
      return 'All included chapters are accessible; some or all are free rather than owned through your library.';
    }
    if (this.accessState === 'upgrade') {
      return 'You have lifetime access to one or more included chapters. Existing checkout may apply eligible chapter-to-subject upgrade credit; checkout confirms the final amount.';
    }
    if (this.accessState === 'partial') {
      return 'Some included chapters are currently accessible in your library.';
    }
    return 'No currently accessible included chapters were found in your library.';
  }

  contextFor(chapter: ProductChapter): CatalogSubjectContext | undefined {
    return this.subjectContexts.get(chapter.subjectId);
  }

  addToCart(): void {
    if (!this.product) {
      return;
    }

    switch (this.cartService.add(this.product)) {
      case 'added': this.cartFeedback = `${this.product.title} added to your cart.`; break;
      case 'duplicate': this.cartFeedback = 'This product is already in your cart.'; break;
      case 'overlap': this.cartFeedback = 'This product overlaps content already in your cart.'; break;
      case 'limit': this.cartFeedback = 'Your cart has reached the maximum of 20 products.'; break;
      default: this.cartFeedback = 'This product cannot be added because it has no available chapter content.';
    }
    this.changeDetector.markForCheck();
  }

  private loadSubjectContexts(subjectIds: number[]): void {
    this.catalogService.getSubjectContexts([...new Set(subjectIds)]).subscribe({
      next: contexts => {
        this.subjectContexts = new Map(contexts.map(context => [context.subjectId, context]));
        this.changeDetector.markForCheck();
      },
      error: () => {
        // Product-provided chapter details remain usable if catalogue labels are unavailable.
      }
    });
  }

  private getAccessState(product: Product, libraryItems: LibraryItem[]): AccessState {
    const chapterIds = new Set(product.chapters.map(chapter => chapter.id));
    const includedItems = libraryItems.filter(item => chapterIds.has(item.chapterId) && item.accessible);
    const ownedChapterIds = new Set(includedItems.map(item => item.chapterId));
    if (!product.chapters.length) {
      return 'available';
    }

    if (ownedChapterIds.size >= chapterIds.size) {
      return 'owned';
    }

    const accessibleChapterIds = new Set([
      ...ownedChapterIds,
      ...product.chapters.filter(chapter => chapter.free).map(chapter => chapter.id)
    ]);
    if (accessibleChapterIds.size >= chapterIds.size) {
      return 'accessible';
    }

    const hasQualifyingChapterAccess = includedItems.some(item =>
      item.grantType === 'CHAPTER' && item.status === 'LIFETIME'
    );
    if (ownedChapterIds.size && product.productType === 'SUBJECT' && hasQualifyingChapterAccess) {
      return 'upgrade';
    }
    return accessibleChapterIds.size ? 'partial' : 'available';
  }
}