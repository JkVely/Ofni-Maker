import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Weather } from '../models/auth.model';

@Injectable({ providedIn: 'root' })
export class WeatherService {
  private readonly base = environment.apiUrl;

  constructor(private readonly http: HttpClient) {}

  byCoords(latitude: number, longitude: number): Observable<Weather> {
    return this.http.get<Weather>(`${this.base}/api/weather`, {
      params: { lat: latitude, lon: longitude },
    });
  }
}
