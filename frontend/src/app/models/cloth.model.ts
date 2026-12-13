import { Category, Slot } from './enums';

export interface Cloth {
  id: number;
  name: string;
  description?: string;
  originalImagePath?: string;
  processedImagePath?: string;
  originalImageUrl?: string;
  processedImageUrl?: string;
  category: Category;
  slot: Slot;
  material?: string;
  colorPalette?: string[];
  warmthScore?: number;
  coverageScore?: number;
  favorite?: boolean;
  longSleeve?: boolean;
}

export interface ClothUpdate {
  name?: string;
  description?: string;
  material?: string;
  favorite?: boolean;
  category?: Category;
  slot?: Slot;
}

export interface PageResult<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  last: boolean;
}
