import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { PageResult } from '../models/cloth.model';
import { ImageStatus, TryOnResult } from '../models/auth.model';
import { Outfit } from '../models/outfit.model';

@Injectable({ providedIn: 'root' })
export class OutfitService {
  private readonly base = environment.apiUrl;

  constructor(private readonly http: HttpClient) {}

  list(page = 0): Observable<PageResult<Outfit>> {
    return this.http.get<PageResult<Outfit>>(`${this.base}/api/outfits`, {
      params: { page, size: 40, sort: 'createdAt,desc' },
    });
  }

  generate(occasion: string, latitude?: number, longitude?: number): Observable<Outfit> {
    return this.http.post<Outfit>(`${this.base}/api/outfits/generate`, { occasion, latitude, longitude });
  }

  save(name: string, occasion: string, clothIds: number[]): Observable<Outfit> {
    return this.http.post<Outfit>(`${this.base}/api/outfits`, { name, occasion, clothIds });
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/api/outfits/${id}`);
  }

  imageStatus(): Observable<ImageStatus> {
    return this.http.get<ImageStatus>(`${this.base}/api/ai/image-generation/status`);
  }

  generateImage(outfitId: number, styleReference: string): Observable<Record<string, unknown>> {
    return this.http.post<Record<string, unknown>>(`${this.base}/api/ai/generate-image`, { outfitId, styleReference });
  }

  tryOn(inputImageUrl: string, outfitId: number): Observable<TryOnResult> {
    return this.http.post<TryOnResult>(`${this.base}/api/ai/try-on`, { inputImageUrl, outfitId });
  }
}
