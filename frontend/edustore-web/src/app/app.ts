
import { ChangeDetectorRef, Component, inject, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink, RouterOutlet } from '@angular/router';
import { AuthService } from './auth.service';
import { CatalogBoard, CatalogChapter, CatalogClass, CatalogSearchResult, CatalogService, CatalogSubject } from './catalog.service';
import { Product } from './product.model';
import { ProductService } from './product.service';
import { CartService } from './cart.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet],
  template: '<router-outlet />'
})
export class App {}

@Component({
  selector: 'app-home-page',
  standalone: true,
  imports: [FormsModule, RouterLink],
  templateUrl: './app.html',
  styleUrl: './app.scss'
})
export class HomePage implements OnInit {
  private readonly authService = inject(AuthService);
  private readonly catalogService = inject(CatalogService);
  private readonly productService = inject(ProductService);
  private readonly cartService = inject(CartService);
  private readonly router = inject(Router);
  private readonly changeDetector = inject(ChangeDetectorRef);
  readonly isAuthenticated = this.authService.isAuthenticated;
  private catalogRequestId = 0;
  private searchRequestId = 0;
  private subjectProductsRequestId = 0;

  get cartCount(): number {
    return this.cartService.count;
  }

  searchQuery = '';
  submittedSearchQuery = '';
  boards: CatalogBoard[] = [];
  classes: CatalogClass[] = [];
  subjects: CatalogSubject[] = [];
  chapters: CatalogChapter[] = [];
  selectedBoard: CatalogBoard | null = null;
  selectedClass: CatalogClass | null = null;
  selectedSubject: CatalogSubject | null = null;
  loading = false;
  searching = false;
  hasSearched = false;
  catalogError = '';
  searchError = '';
  searchResults: CatalogSearchResult[] = [];
  subjectProducts: Product[] = [];
  productsLoading = false;
  productsError = '';

  ngOnInit(): void {
    this.loadBoards();
  }

  loadBoards(): void {
    const requestId = ++this.catalogRequestId;
    this.loading = true;
    this.catalogError = '';
    this.catalogService.getBoards().subscribe({
      next: boards => {
        if (requestId !== this.catalogRequestId) {
          return;
        }
        this.boards = boards;
        this.loading = false;
        this.changeDetector.markForCheck();
      },
      error: () => {
        if (requestId !== this.catalogRequestId) {
          return;
        }
        this.catalogError = 'Could not load the catalogue. Please try again.';
        this.loading = false;
        this.changeDetector.markForCheck();
      }
    });
  }

  selectBoard(board: CatalogBoard): void {
    const requestId = ++this.catalogRequestId;
    this.selectedBoard = board;
    this.selectedClass = null;
    this.selectedSubject = null;
    this.classes = [];
    this.subjects = [];
    this.chapters = [];
    this.resetSubjectProducts();
    this.loading = true;
    this.catalogError = '';
    this.catalogService.getClasses(board.id).subscribe({
      next: classes => {
        if (requestId !== this.catalogRequestId || this.selectedBoard?.id !== board.id) {
          return;
        }
        this.classes = classes;
        this.loading = false;
        this.changeDetector.markForCheck();
      },
      error: () => this.failCatalogLoad(requestId)
    });
  }

  selectClass(schoolClass: CatalogClass): void {
    const requestId = ++this.catalogRequestId;
    this.selectedClass = schoolClass;
    this.selectedSubject = null;
    this.subjects = [];
    this.chapters = [];
    this.resetSubjectProducts();
    this.loading = true;
    this.catalogError = '';
    this.catalogService.getSubjects(schoolClass.id).subscribe({
      next: subjects => {
        if (requestId !== this.catalogRequestId || this.selectedClass?.id !== schoolClass.id) {
          return;
        }
        this.subjects = subjects;
        this.loading = false;
        this.changeDetector.markForCheck();
      },
      error: () => this.failCatalogLoad(requestId)
    });
  }

  selectSubject(subject: CatalogSubject): void {
    const requestId = ++this.catalogRequestId;
    this.selectedSubject = subject;
    this.chapters = [];
    this.loading = true;
    this.catalogError = '';
    this.catalogService.getChapters(subject.id).subscribe({
      next: chapters => {
        if (requestId !== this.catalogRequestId || this.selectedSubject?.id !== subject.id) {
          return;
        }
        this.chapters = chapters;
        this.loading = false;
        this.changeDetector.markForCheck();
      },
      error: () => this.failCatalogLoad(requestId)
    });
    this.loadSubjectProducts(subject.id);
  }

  retryCatalogLoad(): void {
    if (this.selectedSubject) {
      this.selectSubject(this.selectedSubject);
    } else if (this.selectedClass) {
      this.selectClass(this.selectedClass);
    } else if (this.selectedBoard) {
      this.selectBoard(this.selectedBoard);
    } else {
      this.loadBoards();
    }
  }

  search(): void {
    const query = this.searchQuery.trim();
    if (this.searching) {
      return;
    }
    if (!query) {
      this.hasSearched = false;
      this.searchResults = [];
      this.searchError = '';
      return;
    }

    this.hasSearched = true;
    this.searching = true;
    this.submittedSearchQuery = query;
    this.searchError = '';
    this.searchResults = [];
    const requestId = ++this.searchRequestId;
    this.catalogService.searchCatalog(query).subscribe({
      next: results => {
        if (requestId !== this.searchRequestId) {
          return;
        }
        this.searchResults = results;
        this.searching = false;
        this.changeDetector.markForCheck();
      },
      error: () => {
        if (requestId !== this.searchRequestId) {
          return;
        }
        this.searchError = 'Search is unavailable right now. Please try again.';
        this.searching = false;
        this.changeDetector.markForCheck();
      }
    });
  }

  openSearchResult(result: CatalogSearchResult): void {
    this.invalidateCatalogRequest();
    this.searchRequestId++;
    this.selectedBoard = result.board;
    this.classes = result.classes;
    this.selectedClass = result.schoolClass ?? null;
    this.subjects = result.subjects;
    this.selectedSubject = result.subject ?? null;
    this.chapters = result.chapters;
    this.resetSubjectProducts();
    if (this.selectedSubject) {
      this.loadSubjectProducts(this.selectedSubject.id);
    }
    this.catalogError = '';
    this.loading = false;
    this.hasSearched = false;
    this.searching = false;
    this.searchQuery = '';
    this.submittedSearchQuery = '';
    this.searchResults = [];
  }

  backToBoards(): void {
    this.invalidateCatalogRequest();
    this.selectedBoard = null;
    this.selectedClass = null;
    this.selectedSubject = null;
    this.classes = [];
    this.subjects = [];
    this.chapters = [];
    this.resetSubjectProducts();
  }

  backToClasses(): void {
    this.invalidateCatalogRequest();
    this.selectedClass = null;
    this.selectedSubject = null;
    this.subjects = [];
    this.chapters = [];
    this.resetSubjectProducts();
  }

  backToSubjects(): void {
    this.invalidateCatalogRequest();
    this.selectedSubject = null;
    this.chapters = [];
    this.resetSubjectProducts();
  }

  private failCatalogLoad(requestId: number): void {
    if (requestId !== this.catalogRequestId) {
      return;
    }
    this.catalogError = 'Could not load this catalogue level. Please try again.';
    this.loading = false;
    this.changeDetector.markForCheck();
  }

  productTypeLabel(product: Product): string {
    return product.productType.replaceAll('_', ' ').toLowerCase();
  }

  formatPrice(pricePaise: number): string {
    return new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' }).format(pricePaise / 100);
  }

  private loadSubjectProducts(subjectId: number): void {
    const requestId = ++this.subjectProductsRequestId;
    this.subjectProducts = [];
    this.productsError = '';
    this.productsLoading = true;
    this.productService.getProducts().subscribe({
      next: products => {
        if (requestId !== this.subjectProductsRequestId || this.selectedSubject?.id !== subjectId) {
          return;
        }
        this.subjectProducts = products.filter(product =>
          product.chapters.some(chapter => chapter.subjectId === subjectId)
        );
        this.productsLoading = false;
        this.changeDetector.markForCheck();
      },
      error: () => {
        if (requestId !== this.subjectProductsRequestId || this.selectedSubject?.id !== subjectId) {
          return;
        }
        this.productsError = 'Could not load products for this subject.';
        this.productsLoading = false;
        this.changeDetector.markForCheck();
      }
    });
  }

  retrySubjectProducts(): void {
    if (this.selectedSubject) {
      this.loadSubjectProducts(this.selectedSubject.id);
    }
  }

  private resetSubjectProducts(): void {
    this.subjectProductsRequestId++;
    this.subjectProducts = [];
    this.productsLoading = false;
    this.productsError = '';
  }

  private invalidateCatalogRequest(): void {
    this.catalogRequestId++;
    this.loading = false;
    this.catalogError = '';
  }

  logout(): void {
    this.authService.logout();
    void this.router.navigate(['/']);
  }
}
