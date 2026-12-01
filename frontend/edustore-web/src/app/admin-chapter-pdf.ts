import { CommonModule } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { RouterLink } from '@angular/router';
import {
  AdminChapterService,
  BoardOption,
  ChapterOption,
  ClassOption,
  SubjectOption
} from './admin-chapter.service';

@Component({
  selector: 'app-admin-chapter-pdf',
  standalone: true,
  imports: [CommonModule, FormsModule, MatButtonModule, MatCardModule, MatProgressSpinnerModule, RouterLink],
  templateUrl: './admin-chapter-pdf.html',
  styleUrl: './admin-chapter-pdf.scss'
})
export class AdminChapterPdfPage implements OnInit {
  private readonly adminChapterService = inject(AdminChapterService);

  boards: BoardOption[] = [];
  classes: ClassOption[] = [];
  subjects: SubjectOption[] = [];
  chapters: ChapterOption[] = [];
  selectedBoardId = '';
  selectedClassId = '';
  selectedSubjectId = '';
  selectedChapterId = '';
  selectedFile: File | null = null;
  private selectedFileInput: HTMLInputElement | null = null;
  free = false;
  loading = true;
  classesLoading = false;
  subjectsLoading = false;
  chaptersLoading = false;
  saving = false;
  message = '';
  error = '';
  boardsError = '';
  classesError = '';
  subjectsError = '';
  chaptersError = '';
  private boardsRequestId = 0;
  private classesRequestId = 0;
  private subjectsRequestId = 0;
  private chaptersRequestId = 0;

  ngOnInit(): void {
    this.loadBoards();
  }

  retryBoards(): void {
    this.loadBoards();
  }

  retryClasses(): void {
    if (this.selectedBoardId) {
      this.loadClasses(Number(this.selectedBoardId));
    }
  }

  retrySubjects(): void {
    if (this.selectedClassId) {
      this.loadSubjects(Number(this.selectedClassId));
    }
  }

  retryChapters(): void {
    if (this.selectedSubjectId) {
      this.loadChapters(Number(this.selectedSubjectId));
    }
  }

  private loadBoards(): void {
    const requestId = ++this.boardsRequestId;
    this.loading = true;
    this.boardsError = '';
    this.adminChapterService.getBoards().subscribe({
      next: (boards) => {
        if (requestId !== this.boardsRequestId) {
          return;
        }
        this.boards = boards;
        this.loading = false;
      },
      error: () => {
        if (requestId !== this.boardsRequestId) {
          return;
        }
        this.loading = false;
        this.boardsError = 'Could not load the catalogue. Please try again.';
      }
    });
  }

  onBoardChange(): void {
    this.classesRequestId++;
    this.subjectsRequestId++;
    this.chaptersRequestId++;
    this.classes = [];
    this.subjects = [];
    this.chapters = [];
    this.classesLoading = false;
    this.subjectsLoading = false;
    this.chaptersLoading = false;
    this.classesError = '';
    this.subjectsError = '';
    this.chaptersError = '';
    this.selectedClassId = '';
    this.selectedSubjectId = '';
    this.selectedChapterId = '';
    if (this.selectedBoardId) {
      this.loadClasses(Number(this.selectedBoardId));
    }
    this.clearFeedback();
  }

  onClassChange(): void {
    this.subjectsRequestId++;
    this.chaptersRequestId++;
    this.subjects = [];
    this.chapters = [];
    this.subjectsLoading = false;
    this.chaptersLoading = false;
    this.subjectsError = '';
    this.chaptersError = '';
    this.selectedSubjectId = '';
    this.selectedChapterId = '';
    if (this.selectedClassId) {
      this.loadSubjects(Number(this.selectedClassId));
    }
    this.clearFeedback();
  }

  onSubjectChange(): void {
    this.chaptersRequestId++;
    this.chapters = [];
    this.chaptersLoading = false;
    this.chaptersError = '';
    this.selectedChapterId = '';
    if (this.selectedSubjectId) {
      this.loadChapters(Number(this.selectedSubjectId));
    }
    this.clearFeedback();
  }

  private loadClasses(boardId: number): void {
    const requestId = ++this.classesRequestId;
    this.classesLoading = true;
    this.classesError = '';
    this.adminChapterService.getClasses(boardId).subscribe({
      next: (classes) => {
        if (requestId !== this.classesRequestId || this.selectedBoardId !== String(boardId)) {
          return;
        }
        this.classes = classes;
        this.classesLoading = false;
      },
      error: () => {
        if (requestId !== this.classesRequestId || this.selectedBoardId !== String(boardId)) {
          return;
        }
        this.classesLoading = false;
        this.classesError = 'Could not load classes for this board.';
      }
    });
  }

  private loadSubjects(classId: number): void {
    const requestId = ++this.subjectsRequestId;
    this.subjectsLoading = true;
    this.subjectsError = '';
    this.adminChapterService.getSubjects(classId).subscribe({
      next: (subjects) => {
        if (requestId !== this.subjectsRequestId || this.selectedClassId !== String(classId)) {
          return;
        }
        this.subjects = subjects;
        this.subjectsLoading = false;
      },
      error: () => {
        if (requestId !== this.subjectsRequestId || this.selectedClassId !== String(classId)) {
          return;
        }
        this.subjectsLoading = false;
        this.subjectsError = 'Could not load subjects for this class.';
      }
    });
  }

  private loadChapters(subjectId: number): void {
    const requestId = ++this.chaptersRequestId;
    this.chaptersLoading = true;
    this.chaptersError = '';
    this.adminChapterService.getChapters(subjectId).subscribe({
      next: (chapters) => {
        if (requestId !== this.chaptersRequestId || this.selectedSubjectId !== String(subjectId)) {
          return;
        }
        this.chapters = chapters;
        this.chaptersLoading = false;
      },
      error: () => {
        if (requestId !== this.chaptersRequestId || this.selectedSubjectId !== String(subjectId)) {
          return;
        }
        this.chaptersLoading = false;
        this.chaptersError = 'Could not load chapters for this subject.';
      }
    });
  }

  onChapterChange(): void {
    this.selectedFile = null;
    if (this.selectedFileInput) {
      this.selectedFileInput.value = '';
    }
    const chapter = this.chapters.find((item) => item.id === Number(this.selectedChapterId));
    this.free = chapter?.free ?? false;
    this.clearFeedback();
  }

  onFileChange(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.selectedFileInput = input;
    this.selectedFile = input.files?.item(0) ?? null;
    this.clearFeedback();
  }

  saveChapter(): void {
    if (!this.selectedChapterId) {
      this.error = 'Select a chapter first.';
      return;
    }
    this.saving = true;
    this.clearFeedback();
    this.adminChapterService.updateChapter(Number(this.selectedChapterId), this.free, this.selectedFile).subscribe({
      next: (response) => {
        this.saving = false;
        this.message = response.pdfUploaded
          ? 'Chapter PDF uploaded and access settings saved.'
          : 'Chapter access settings saved.';
        const chapter = this.chapters.find((item) => item.id === response.chapterId);
        if (chapter) {
          chapter.free = response.free;
        }
        this.selectedFile = null;
        if (this.selectedFileInput) {
          this.selectedFileInput.value = '';
        }
      },
      error: () => {
        this.saving = false;
        this.error = 'Could not save this chapter. Check the PDF and try again.';
      }
    });
  }

  private clearFeedback(): void {
    this.message = '';
    this.error = '';
  }
}