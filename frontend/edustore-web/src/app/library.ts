import { CommonModule } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { MatCardModule } from '@angular/material/card';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { RouterLink } from '@angular/router';
import { LibraryItem } from './library.model';
import { LibraryService } from './library.service';

@Component({
  selector: 'app-my-library',
  standalone: true,
  imports: [CommonModule, MatCardModule, MatProgressSpinnerModule, RouterLink],
  templateUrl: './library.html',
  styleUrl: './library.scss'
})
export class MyLibraryPage implements OnInit {
  private readonly libraryService = inject(LibraryService);

  items: LibraryItem[] = [];
  loading = true;
  hasError = false;

  ngOnInit(): void {
    this.loadLibrary();
  }

  retryLoad(): void {
    if (!this.loading) {
      this.loadLibrary();
    }
  }

  private loadLibrary(): void {
    this.loading = true;
    this.hasError = false;
    this.libraryService.getLibrary().subscribe({
      next: (items) => {
        this.items = items;
        this.loading = false;
      },
      error: () => {
        this.hasError = true;
        this.loading = false;
      }
    });
  }

  accessLabel(item: LibraryItem): string {
    if (item.status === 'LIFETIME') {
      return 'Lifetime Access';
    }
    if (item.status === 'EXPIRED') {
      return 'Expired';
    }
    return 'Active Pass';
  }
}