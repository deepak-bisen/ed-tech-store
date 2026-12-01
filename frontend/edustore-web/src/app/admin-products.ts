import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { RouterLink } from '@angular/router';
import { forkJoin, Observable } from 'rxjs';
import { AdminBoard, AdminCatalogService, AdminChapter, AdminClass, AdminSubject } from './admin-catalog.service';
import { AdminProductsService, CreateAdminProductRequest } from './admin-products.service';
import { Product, ProductType } from './product.model';
import { ProductService } from './product.service';

type MappingKind = 'chapter' | 'subject' | 'class';

interface ProductMapping {
  kind: MappingKind;
  id: number;
  label: string;
}

@Component({
  selector: 'app-admin-products',
  standalone: true,
  imports: [CommonModule, FormsModule, MatButtonModule, MatCardModule, MatProgressSpinnerModule, RouterLink],
  templateUrl: './admin-products.html',
  styleUrl: './admin-products.scss'
})
export class AdminProductsPage implements OnInit {
  private readonly catalogService = inject(AdminCatalogService);
  private readonly productsService = inject(AdminProductsService);
  private readonly productService = inject(ProductService);

  readonly productTypes: { value: ProductType; label: string }[] = [
    { value: 'CHAPTER', label: 'Chapter' },
    { value: 'SUBJECT', label: 'Subject' },
    { value: 'BUNDLE', label: 'Bundle' },
    { value: 'MONTHLY_PASS', label: 'Monthly pass' },
    { value: 'ANNUAL_PASS', label: 'Annual pass' }
  ];

  boards: AdminBoard[] = [];
  classes: AdminClass[] = [];
  subjects: AdminSubject[] = [];
  chapters: AdminChapter[] = [];
  products: Product[] = [];
  loading = true;
  initialLoadError = false;
  saving = false;
  error = '';
  message = '';
  mappingFailures: ProductMapping[] = [];
  pendingProductId: number | null = null;

  title = '';
  description = '';
  priceRupees = '';
  productType: ProductType = 'CHAPTER';
  selectedBoardId: number | null = null;
  selectedClassId: number | null = null;
  selectedSubjectId: number | null = null;
  selectedChapterId: number | null = null;
  bundleSubjectIds: number[] = [];
  bundleChapterIds: number[] = [];

  ngOnInit(): void {
    this.loadInitialData();
  }

  retryInitialLoad(): void {
    if (!this.loading) {
      this.loadInitialData();
    }
  }

  private loadInitialData(): void {
    this.loading = true;
    this.initialLoadError = false;
    this.error = '';
    forkJoin({
      boards: this.catalogService.getBoards(),
      classes: this.catalogService.getClasses(),
      subjects: this.catalogService.getSubjects(),
      chapters: this.catalogService.getChapters(),
      products: this.productService.getProducts()
    }).subscribe({
      next: result => {
        this.boards = result.boards;
        this.classes = result.classes;
        this.subjects = result.subjects;
        this.chapters = result.chapters;
        this.products = result.products;
        this.loading = false;
        this.initialLoadError = false;
      },
      error: () => {
        this.loading = false;
        this.initialLoadError = true;
        this.error = 'Could not load products and catalogue options. Please try again.';
      }
    });
  }

  get isPass(): boolean {
    return this.productType === 'MONTHLY_PASS' || this.productType === 'ANNUAL_PASS';
  }

  get effectiveDuration(): number | null {
    if (this.productType === 'MONTHLY_PASS') return 30;
    if (this.productType === 'ANNUAL_PASS') return 365;
    return null;
  }

  get failedMappingNames(): string {
    return this.mappingFailures.map(item => item.label).join(', ');
  }

  get availableClasses(): AdminClass[] {
    return this.classes.filter(item => item.active && item.boardId === this.selectedBoardId);
  }

  get availableSubjects(): AdminSubject[] {
    return this.subjects.filter(item => item.active && item.classId === this.selectedClassId);
  }

  get availableChapters(): AdminChapter[] {
    return this.chapters.filter(item => item.active && item.subjectId === this.selectedSubjectId);
  }

  get availableBundleChapters(): AdminChapter[] {
    const subjectIds = new Set(this.availableSubjects.map(item => item.id));
    return this.chapters.filter(item => item.active && subjectIds.has(item.subjectId));
  }

  boardName(boardId: number): string {
    return this.boards.find(item => item.id === boardId)?.name ?? 'Board';
  }

  chapterLabelForDisplay(chapter: AdminChapter): string {
    const subject = this.subjects.find(item => item.id === chapter.subjectId);
    return `${chapter.chapterNumber}. ${chapter.title}${subject ? ` · ${subject.name}` : ''}`;
  }

  onTypeChange(): void {
    this.selectedBoardId = null;
    this.selectedClassId = null;
    this.selectedSubjectId = null;
    this.selectedChapterId = null;
    this.bundleSubjectIds = [];
    this.bundleChapterIds = [];
    this.clearFeedback();
  }

  onBoardChange(): void {
    this.selectedClassId = null;
    this.selectedSubjectId = null;
    this.selectedChapterId = null;
    this.bundleSubjectIds = [];
    this.bundleChapterIds = [];
    this.clearFeedback();
  }

  onClassChange(): void {
    this.selectedSubjectId = null;
    this.selectedChapterId = null;
    this.bundleSubjectIds = [];
    this.bundleChapterIds = [];
    this.clearFeedback();
  }

  onSubjectChange(): void {
    this.selectedChapterId = null;
    this.clearFeedback();
  }

  toggleBundleSubject(subjectId: number, event: Event): void {
    this.bundleSubjectIds = this.toggleId(this.bundleSubjectIds, subjectId, (event.target as HTMLInputElement).checked);
  }

  toggleBundleChapter(chapterId: number, event: Event): void {
    this.bundleChapterIds = this.toggleId(this.bundleChapterIds, chapterId, (event.target as HTMLInputElement).checked);
  }

  saveProduct(): void {
    if (this.saving) return;
    const request = this.createRequest();
    if (!request) return;
    const mappings = this.createMappings();
    if (!mappings) return;

    this.saving = true;
    this.clearFeedback();
    this.productsService.createProduct(request).subscribe({
      next: product => {
        this.products = [product, ...this.products.filter(item => item.id !== product.id)];
        this.resetForm();
        this.message = `Product #${product.id} created. Saving its inclusions…`;
        this.saveMappings(product.id, mappings, 0, []);
      },
      error: response => {
        this.saving = false;
        this.error = this.apiError(response, 'Could not create the product. Check the fields and try again.');
      }
    });
  }

  retryFailedMappings(): void {
    if (this.saving || this.pendingProductId === null || !this.mappingFailures.length) return;
    const failed = this.mappingFailures;
    this.mappingFailures = [];
    this.saving = true;
    this.clearFeedback();
    this.saveMappings(this.pendingProductId, failed, 0, []);
  }

  chapterSummary(product: Product): string {
    if (!product.chapters.length) return 'No chapter coverage was returned by the product API.';
    const names = product.chapters.map(chapter => `${chapter.chapterNumber ?? ''} ${chapter.title}`.trim());
    return `${product.chapters.length} chapter${product.chapters.length === 1 ? '' : 's'}: ${names.join(', ')}`;
  }

  private createRequest(): CreateAdminProductRequest | null {
    const name = this.title.trim();
    if (!name) {
      this.error = 'Product name is required.';
      return null;
    }
    if (!/^[0-9]+(?:\.[0-9]{1,2})?$/.test(this.priceRupees.trim())) {
      this.error = 'Enter a non-negative INR price with up to two decimal places.';
      return null;
    }
    const [rupees, paise = ''] = this.priceRupees.trim().split('.');
    const pricePaise = Number(rupees) * 100 + Number(paise.padEnd(2, '0') || 0);
    if (!Number.isSafeInteger(pricePaise)) {
      this.error = 'The entered price is too large.';
      return null;
    }
    return {
      title: name,
      description: this.description.trim() || null,
      productType: this.productType,
      pricePaise,
      accessDays: this.effectiveDuration
    };
  }

  private createMappings(): ProductMapping[] | null {
    if (this.productType === 'CHAPTER') {
      const chapter = this.availableChapters.find(item => item.id === this.selectedChapterId);
      if (!chapter) {
        this.error = 'Select a board, class, subject, and chapter.';
        return null;
      }
      return [{ kind: 'chapter', id: chapter.id, label: this.chapterLabelForDisplay(chapter) }];
    }
    if (this.productType === 'SUBJECT') {
      const subject = this.availableSubjects.find(item => item.id === this.selectedSubjectId);
      if (!subject) {
        this.error = 'Select a board, class, and subject.';
        return null;
      }
      return [{ kind: 'subject', id: subject.id, label: subject.name }];
    }
    if (this.productType === 'BUNDLE') {
      const selectedSubjects = this.availableSubjects.filter(item => this.bundleSubjectIds.includes(item.id));
      const selectedChapters = this.availableBundleChapters.filter(item => this.bundleChapterIds.includes(item.id));
      const mappings = [
        ...selectedSubjects.map(item => ({ kind: 'subject' as const, id: item.id, label: item.name })),
        ...selectedChapters.map(item => ({ kind: 'chapter' as const, id: item.id, label: this.chapterLabelForDisplay(item) }))
      ];
      if (!mappings.length) {
        this.error = 'Select at least one subject or chapter for the bundle.';
        return null;
      }
      return mappings;
    }
    const schoolClass = this.availableClasses.find(item => item.id === this.selectedClassId);
    if (!schoolClass) {
      this.error = 'Select a board and class for the pass.';
      return null;
    }
    return [{ kind: 'class', id: schoolClass.id, label: schoolClass.name }];
  }

  private saveMappings(productId: number, mappings: ProductMapping[], index: number, failures: ProductMapping[]): void {
    if (index >= mappings.length) {
      this.saving = false;
      this.mappingFailures = failures;
      this.pendingProductId = failures.length ? productId : null;
      if (failures.length) {
        this.error = `Product #${productId} was created, but ${failures.length} inclusion mapping(s) failed. Retry the failed mappings below; do not create the product again.`;
      } else {
        this.message = `Product #${productId} and all inclusions were saved.`;
      }
      this.refreshProducts();
      return;
    }

    const mapping = mappings[index];
    this.mapProduct(productId, mapping).subscribe({
      next: () => this.saveMappings(productId, mappings, index + 1, failures),
      error: () => this.saveMappings(productId, mappings, index + 1, [...failures, mapping])
    });
  }

  private mapProduct(productId: number, mapping: ProductMapping): Observable<void> {
    if (mapping.kind === 'chapter') return this.productsService.mapChapter(productId, mapping.id);
    if (mapping.kind === 'subject') return this.productsService.mapSubject(productId, mapping.id);
    return this.productsService.mapClass(productId, mapping.id);
  }

  private refreshProducts(): void {
    this.productService.getProducts().subscribe({
      next: products => this.products = products,
      error: () => {
        if (!this.error) this.message += ' The product was saved, but the list could not be refreshed.';
      }
    });
  }

  private toggleId(values: number[], id: number, selected: boolean): number[] {
    return selected ? [...new Set([...values, id])] : values.filter(value => value !== id);
  }

  private resetForm(): void {
    this.title = '';
    this.description = '';
    this.priceRupees = '';
    this.productType = 'CHAPTER';
    this.selectedBoardId = null;
    this.selectedClassId = null;
    this.selectedSubjectId = null;
    this.selectedChapterId = null;
    this.bundleSubjectIds = [];
    this.bundleChapterIds = [];
  }

  private apiError(response: unknown, fallback: string): string {
    if (response instanceof HttpErrorResponse && typeof response.error?.message === 'string') {
      return response.error.message;
    }
    return fallback;
  }

  private clearFeedback(): void {
    this.error = '';
    this.message = '';
  }
}