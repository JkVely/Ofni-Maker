export interface Session {
  token: string;
  userId: number;
  username: string;
}

export interface LoginRequest {
  username: string;
  password: string;
}

export interface RegisterRequest {
  username: string;
  email: string;
  password: string;
}

export interface Weather {
  temperature: number;
  unit: string;
}

export interface ImageStatus {
  available: boolean;
  model: string;
  modelType?: string;
  provider: string;
  endpoint: string;
  note: string;
}

export interface PersonalPhotoResult {
  imageUrl: string;
  userId: number;
}

export interface TryOnResult {
  status: string;
  inputImageUrl: string;
  outfitId: number;
  available: boolean;
  message: string;
}
