import { Cloth } from './cloth.model';
import { Occasion, Season } from './enums';

export interface Outfit {
  id: number;
  name: string;
  description?: string;
  season?: Season;
  occasion?: Occasion;
  minTemperature?: number;
  maxTemperature?: number;
  imagePath?: string;
  imageUrl?: string;
  generatedByAi?: boolean;
  items: Cloth[];
}

export interface OutfitGenerateRequest {
  occasion: string;
  latitude?: number;
  longitude?: number;
}

export interface OutfitSaveRequest {
  name: string;
  occasion: string;
  clothIds: number[];
}
