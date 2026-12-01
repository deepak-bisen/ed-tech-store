export interface LibraryItem {
  entitlementId: number;
  chapterId: number;
  chapterTitle: string;
  chapterNumber: number;
  subjectId: number;
  subjectName: string;
  classId: number;
  className: string;
  classNumber: number;
  boardId: number;
  boardName: string;
  productTitle: string | null;
  grantType: string;
  accessType: 'LIFETIME' | 'TIME_LIMITED';
  status: 'LIFETIME' | 'ACTIVE' | 'EXPIRED';
  accessible: boolean;
  grantedAt: string;
  expiresAt: string | null;
}