import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Cloth, ClothUpdate, PageResult } from '../models/cloth.model';

@Injectable({ providedIn: 'root' })
export class ClothService {
  private readonly base = environment.apiUrl;

  constructor(private readonly http: HttpClient) {}

  list(page = 0): Observable<PageResult<Cloth>> {
    return this.http.get<PageResult<Cloth>>(`${this.base}/api/cloths`, {
      params: { page, size: 40, sort: 'createdAt,desc' },
    });
  }

  upload(file: File): Observable<Cloth> {
    const body = new FormData();
    body.append('image', file);
    return this.http.post<Cloth>(`${this.base}/api/cloths`, body);
  }

  update(id: number, changes: ClothUpdate): Observable<Cloth> {
    return this.http.put<Cloth>(`${this.base}/api/cloths/${id}`, changes);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/api/cloths/${id}`);
  }
}
