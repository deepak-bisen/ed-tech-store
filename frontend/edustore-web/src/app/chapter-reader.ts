import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnDestroy, OnInit, inject } from '@angular/core';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { Subscription } from 'rxjs';
import { ChapterContentService } from './chapter-content.service';

type ReaderError = 'LOCKED' | 'NOT_FOUND' | 'UNAUTHORIZED' | 'GENERAL';

@Component({
  selector: 'app-chapter-reader',
  standalone: true,
  imports: [CommonModule, MatProgressSpinnerModule, RouterLink],
  templateUrl: './chapter-reader.html',
  styleUrl: './chapter-reader.scss'
})
export class ChapterReaderPage implements OnInit, OnDestroy {
  private readonly route = inject(ActivatedRoute);
  private readonly chapterContentService = inject(ChapterContentService);
  private readonly sanitizer = inject(DomSanitizer);
  private request?: Subscription;
  private objectUrl?: string;
  private chapterId: number | null = null;

  loading = true;
  error: ReaderError | null = null;
  pdfUrl: SafeResourceUrl | null = null;

  ngOnInit(): void {
    const chapterId = Number(this.route.snapshot.paramMap.get('chapterId'));
    if (!Number.isSafeInteger(chapterId) || chapterId <= 0) {
      this.error = 'NOT_FOUND';
      this.loading = false;
      return;
    }

    this.chapterId = chapterId;
    this.loadContent(chapterId);
  }

  retryLoad(): void {
    if (this.error === 'GENERAL' && !this.loading && this.chapterId !== null) {
      this.loadContent(this.chapterId);
    }
  }

  private loadContent(chapterId: number): void {
    this.request?.unsubscribe();
    this.loading = true;
    this.error = null;
    this.pdfUrl = null;
    this.request = this.chapterContentService.getContent(chapterId).subscribe({
      next: (pdf) => {
        this.objectUrl = URL.createObjectURL(pdf);
        this.pdfUrl = this.sanitizer.bypassSecurityTrustResourceUrl(this.objectUrl);
        this.loading = false;
      },
      error: (response: HttpErrorResponse) => {
        this.error = response.status === 403 ? 'LOCKED'
          : response.status === 404 ? 'NOT_FOUND'
            : response.status === 401 ? 'UNAUTHORIZED' : 'GENERAL';
        this.loading = false;
      }
    });
  }

  ngOnDestroy(): void {
    this.request?.unsubscribe();
    if (this.objectUrl) {
      URL.revokeObjectURL(this.objectUrl);
    }
  }
}