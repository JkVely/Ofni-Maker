import { CommonModule } from '@angular/common';
import { Component, EventEmitter, Input, Output } from '@angular/core';
import { AuthService } from '../../services/auth.service';
import { Weather } from '../../models/auth.model';

@Component({
  selector: 'app-header',
  standalone: true,
  imports: [CommonModule],
  template: `
    <header class="topbar">
      <div class="mobile-brand"><span class="brand-stamp">お</span> OFNI</div>
      <div class="top-date">
        <span class="top-date-mark">✳</span>
        <span>{{ today | date:'EEEE, d MMMM':'':'es' | titlecase }}</span>
        <span class="date-rule"></span>
        <span class="top-weather" *ngIf="weather">{{ weather.temperature }}{{ weather.unit }}</span>
        <button *ngIf="!weather" class="location-link" type="button" (click)="refreshWeather.emit()">Añadir clima</button>
      </div>
      <button class="avatar-top" type="button" aria-label="Cerrar sesión" (click)="logout.emit()">
        {{ auth.session?.username?.slice(0, 1)?.toUpperCase() }}
      </button>
    </header>
  `,
})
export class HeaderComponent {
  @Input() weather?: Weather;
  @Output() refreshWeather = new EventEmitter<void>();
  @Output() logout = new EventEmitter<void>();
  readonly today = new Date();

  constructor(readonly auth: AuthService) {}
}
