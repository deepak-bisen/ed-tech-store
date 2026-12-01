export type ProductType = 'CHAPTER' | 'SUBJECT' | 'BUNDLE' | 'MONTHLY_PASS' | 'ANNUAL_PASS';

export interface ProductChapter {
  id: number;
  title: string;
  chapterNumber: number | null;
  description: string | null;
  free: boolean;
  subjectId: number;
}

export interface Product {
  id: number;
  title: string;
  description: string | null;
  productType: ProductType;
  pricePaise: number;
  accessDays: number | null;
  chapters: ProductChapter[];
}