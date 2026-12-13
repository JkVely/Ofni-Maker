import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { PersonalPhotoResult } from '../models/auth.model';

@Injectable({ providedIn: 'root' })
export class PersonalPhotoService {
  private readonly base = environment.apiUrl;

  constructor(private readonly http: HttpClient) {}

  upload(file: File): Observable<PersonalPhotoResult> {
    const body = new FormData();
    body.append('image', file);
    return this.http.post<PersonalPhotoResult>(`${this.base}/api/users/photo`, body);
  }
}
