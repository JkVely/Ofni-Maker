import { Injectable } from '@angular/core';
import { BehaviorSubject } from 'rxjs';
import { Weather } from '../models/auth.model';

@Injectable({ providedIn: 'root' })
export class AppStateService {
  readonly garmentCount$ = new BehaviorSubject<number>(0);
  readonly outfitCount$ = new BehaviorSubject<number>(0);
  readonly weather$ = new BehaviorSubject<Weather | null>(null);

  setGarmentCount(value: number): void {
    this.garmentCount$.next(value);
  }

  setOutfitCount(value: number): void {
    this.outfitCount$.next(value);
  }

  setWeather(value: Weather | null): void {
    this.weather$.next(value);
  }

  reset(): void {
    this.garmentCount$.next(0);
    this.outfitCount$.next(0);
    this.weather$.next(null);
  }
}
