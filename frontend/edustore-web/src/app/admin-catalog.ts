import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { RouterLink } from '@angular/router';
import { forkJoin, Observable } from 'rxjs';
import {
  AdminBoard,
  AdminCatalogService,
  AdminChapter,
  AdminClass,
  AdminSubject,
  BoardWrite,
  ChapterWrite,
  ClassWrite,
  SubjectWrite
} from './admin-catalog.service';

@Component({
  selector: 'app-admin-catalog',
  standalone: true,
  imports: [CommonModule, FormsModule, MatButtonModule, MatCardModule, MatProgressSpinnerModule, RouterLink],
  templateUrl: './admin-catalog.html',
  styleUrl: './admin-catalog.scss'
})
export class AdminCatalogPage implements OnInit {
  private readonly catalogService = inject(AdminCatalogService);

  boards: AdminBoard[] = [];
  classes: AdminClass[] = [];
  subjects: AdminSubject[] = [];
  chapters: AdminChapter[] = [];
  loading = true;
  loadError = false;
  saving = false;
  deleting = false;
  message = '';
  error = '';

  editingBoardId: number | null = null;
  boardForm: BoardWrite = this.newBoardForm();
  editingClassId: number | null = null;
  classForm: Partial<ClassWrite> = { boardId: undefined, name: '', classNumber: undefined, active: true };
  editingSubjectId: number | null = null;
  subjectForm: Partial<SubjectWrite> = { classId: undefined, name: '', code: '', description: '', active: true };
  editingChapterId: number | null = null;
  chapterForm: Partial<ChapterWrite> = {
    subjectId: undefined, title: '', chapterNumber: undefined, description: '', active: true
  };

  ngOnInit(): void {
    this.loadCatalog();
  }

  saveBoard(): void {
    if (!this.boardForm.name.trim() || !this.boardForm.code.trim()) {
      this.error = 'Board name and code are required.';
      return;
    }
    this.runSave(this.catalogService.saveBoard(this.editingBoardId, this.boardForm), 'Board saved.', () => {
      this.editingBoardId = null;
      this.boardForm = this.newBoardForm();
    });
  }

  editBoard(board: AdminBoard): void {
    this.editingBoardId = board.id;
    this.boardForm = { name: board.name, code: board.code, description: board.description ?? '', active: board.active };
    this.clearFeedback();
  }

  saveClass(): void {
    if (!this.classForm.boardId || !this.classForm.name?.trim() || !this.classForm.classNumber) {
      this.error = 'Choose a board and enter a class name and number.';
      return;
    }
    const request: ClassWrite = {
      boardId: this.classForm.boardId,
      name: this.classForm.name,
      classNumber: this.classForm.classNumber,
      active: this.classForm.active ?? true
    };
    this.runSave(this.catalogService.saveClass(this.editingClassId, request), 'Class saved.', () => {
      this.editingClassId = null;
      this.classForm = { boardId: undefined, name: '', classNumber: undefined, active: true };
    });
  }

  editClass(item: AdminClass): void {
    this.editingClassId = item.id;
    this.classForm = { boardId: item.boardId, name: item.name, classNumber: item.classNumber, active: item.active };
    this.clearFeedback();
  }

  saveSubject(): void {
    if (!this.subjectForm.classId || !this.subjectForm.name?.trim() || !this.subjectForm.code?.trim()) {
      this.error = 'Choose a class and enter a subject name and code.';
      return;
    }
    const request: SubjectWrite = {
      classId: this.subjectForm.classId,
      name: this.subjectForm.name,
      code: this.subjectForm.code,
      description: this.subjectForm.description ?? '',
      active: this.subjectForm.active ?? true
    };
    this.runSave(this.catalogService.saveSubject(this.editingSubjectId, request), 'Subject saved.', () => {
      this.editingSubjectId = null;
      this.subjectForm = { classId: undefined, name: '', code: '', description: '', active: true };
    });
  }

  editSubject(item: AdminSubject): void {
    this.editingSubjectId = item.id;
    this.subjectForm = {
      classId: item.classId, name: item.name, code: item.code,
      description: item.description ?? '', active: item.active
    };
    this.clearFeedback();
  }

  saveChapter(): void {
    if (!this.chapterForm.subjectId || !this.chapterForm.title?.trim() || !this.chapterForm.chapterNumber) {
      this.error = 'Choose a subject and enter a chapter title and number.';
      return;
    }
    const request: ChapterWrite = {
      subjectId: this.chapterForm.subjectId,
      title: this.chapterForm.title,
      chapterNumber: this.chapterForm.chapterNumber,
      description: this.chapterForm.description ?? '',
      active: this.chapterForm.active ?? true
    };
    this.runSave(this.catalogService.saveChapter(this.editingChapterId, request), 'Chapter saved.', () => {
      this.editingChapterId = null;
      this.chapterForm = { subjectId: undefined, title: '', chapterNumber: undefined, description: '', active: true };
    });
  }

  editChapter(item: AdminChapter): void {
    this.editingChapterId = item.id;
    this.chapterForm = {
      subjectId: item.subjectId, title: item.title, chapterNumber: item.chapterNumber,
      description: item.description ?? '', active: item.active
    };
    this.clearFeedback();
  }

  deleteBoard(item: AdminBoard): void {
    this.runDelete(() => this.catalogService.deleteBoard(item.id), 'Board deleted.');
  }

  deleteClass(item: AdminClass): void {
    this.runDelete(() => this.catalogService.deleteClass(item.id), 'Class deleted.');
  }

  deleteSubject(item: AdminSubject): void {
    this.runDelete(() => this.catalogService.deleteSubject(item.id), 'Subject deleted.');
  }

  deleteChapter(item: AdminChapter): void {
    this.runDelete(() => this.catalogService.deleteChapter(item.id), 'Chapter deleted.');
  }

  cancelEdit(entity: 'board' | 'class' | 'subject' | 'chapter'): void {
    if (entity === 'board') {
      this.editingBoardId = null;
      this.boardForm = this.newBoardForm();
    } else if (entity === 'class') {
      this.editingClassId = null;
      this.classForm = { boardId: undefined, name: '', classNumber: undefined, active: true };
    } else if (entity === 'subject') {
      this.editingSubjectId = null;
      this.subjectForm = { classId: undefined, name: '', code: '', description: '', active: true };
    } else {
      this.editingChapterId = null;
      this.chapterForm = { subjectId: undefined, title: '', chapterNumber: undefined, description: '', active: true };
    }
    this.clearFeedback();
  }

  boardName(id: number): string {
    return this.boards.find(item => item.id === id)?.name ?? 'Unknown board';
  }

  className(id: number): string {
    const item = this.classes.find(value => value.id === id);
    return item ? `${item.name} · ${this.boardName(item.boardId)}` : 'Unknown class';
  }

  subjectName(id: number): string {
    const item = this.subjects.find(value => value.id === id);
    return item ? `${item.name} · ${this.className(item.classId)}` : 'Unknown subject';
  }

  private loadCatalog(): void {
    this.loading = true;
    this.loadError = false;
    forkJoin({
      boards: this.catalogService.getBoards(),
      classes: this.catalogService.getClasses(),
      subjects: this.catalogService.getSubjects(),
      chapters: this.catalogService.getChapters()
    }).subscribe({
      next: (catalog) => {
        this.boards = catalog.boards;
        this.classes = catalog.classes;
        this.subjects = catalog.subjects;
        this.chapters = catalog.chapters;
        this.loading = false;
      },
      error: (response: HttpErrorResponse) => {
        this.loading = false;
        this.loadError = true;
        this.error = this.errorMessage(response, 'Could not load catalogue records.');
      }
    });
  }

  retryCatalogLoad(): void {
    if (!this.loading) {
      this.error = '';
      this.loadCatalog();
    }
  }

  private runSave<T>(operation: Observable<T>, successMessage: string, afterSuccess: () => void): void {
    this.saving = true;
    this.clearFeedback();
    operation.subscribe({
      next: () => {
        this.saving = false;
        this.message = successMessage;
        afterSuccess();
        this.loadCatalog();
      },
      error: (response: HttpErrorResponse) => {
        this.saving = false;
        this.error = this.errorMessage(response, 'Could not save this catalogue item.');
      }
    });
  }

  private runDelete(operation: () => Observable<void>, successMessage: string): void {
    if (this.deleting) {
      return;
    }
    this.deleting = true;
    this.clearFeedback();
    operation().subscribe({
      next: () => {
        this.deleting = false;
        this.message = successMessage;
        this.loadCatalog();
      },
      error: (response: HttpErrorResponse) => {
        this.deleting = false;
        this.error = this.errorMessage(response, 'Could not delete this item. It may still be in use.');
      }
    });
  }

  private errorMessage(response: HttpErrorResponse, fallback: string): string {
    return response.error?.message ?? response.error?.detail ?? fallback;
  }

  private clearFeedback(): void {
    this.message = '';
    this.error = '';
    this.loadError = false;
  }

  private newBoardForm(): BoardWrite {
    return { name: '', code: '', description: '', active: true };
  }
}