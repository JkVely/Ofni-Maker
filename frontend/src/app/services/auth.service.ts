import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { BehaviorSubject, Observable, tap } from 'rxjs';
import { environment } from '../../environments/environment';
import { LoginRequest, RegisterRequest, Session } from '../models/auth.model';

const STORAGE_KEY = 'ofni-session';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly base = environment.apiUrl;
  private readonly sessionSubject = new BehaviorSubject<Session | null>(this.restore());
  readonly session$: Observable<Session | null> = this.sessionSubject.asObservable();

  constructor(private readonly http: HttpClient) {}

  get session(): Session | null {
    return this.sessionSubject.value;
  }

  get token(): string | null {
    return this.sessionSubject.value?.token ?? null;
  }

  get isAuthenticated(): boolean {
    return this.sessionSubject.value !== null;
  }

  login(body: LoginRequest): Observable<Session> {
    return this.http.post<Session>(`${this.base}/api/auth/login`, body)
      .pipe(tap(session => this.store(session)));
  }

  register(body: RegisterRequest): Observable<Session> {
    return this.http.post<Session>(`${this.base}/api/auth/register`, body)
      .pipe(tap(session => this.store(session)));
  }

  logout(): void {
    localStorage.removeItem(STORAGE_KEY);
    this.sessionSubject.next(null);
  }

  private store(session: Session): void {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(session));
    this.sessionSubject.next(session);
  }

  private restore(): Session | null {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) {
      return null;
    }
    try {
      return JSON.parse(raw) as Session;
    } catch {
      localStorage.removeItem(STORAGE_KEY);
      return null;
    }
  }
}
