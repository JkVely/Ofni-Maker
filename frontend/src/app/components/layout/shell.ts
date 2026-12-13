import { CommonModule } from '@angular/common';
import { Component, OnInit } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { HeaderComponent } from './header';
import { BottomNavComponent } from './bottom-nav';
import { AuthService } from '../../services/auth.service';
import { AppStateService } from '../../services/app-state.service';
import { ClothService } from '../../services/cloth.service';
import { OutfitService } from '../../services/outfit.service';
import { WeatherService } from '../../services/weather.service';

@Component({
  selector: 'app-shell',
  standalone: true,
  imports: [CommonModule, RouterOutlet, RouterLink, RouterLinkActive, HeaderComponent, BottomNavComponent],
  template: `
    <div class="app-shell product-shell">
      <aside class="side-rail">
        <a class="brand-lockup side-brand" routerLink="/home"><span class="brand-stamp">お</span> OFNI</a>
        <div class="rail-edition"><span>ARMARIO</span><strong>{{ (state.garmentCount$ | async) | number:'2.0' }}<i> piezas</i></strong></div>
        <nav class="rail-nav" aria-label="Navegación principal">
          <a routerLink="/home" routerLinkActive="selected"><span class="nav-symbol">◉</span><span>Mi día</span></a>
          <a routerLink="/closet" routerLinkActive="selected"><span class="nav-symbol">▤</span><span>Prendas</span><span class="nav-count">{{ state.garmentCount$ | async }}</span></a>
          <a routerLink="/outfits" routerLinkActive="selected"><span class="nav-symbol">✳</span><span>Combinaciones</span><span class="nav-count">{{ state.outfitCount$ | async }}</span></a>
        </nav>
        <div class="rail-bottom">
          <div class="rail-season"><span class="red-dot"></span><span>VESTIR MEJOR<br>EMPIEZA POR MIRAR.</span></div>
          <button type="button" class="account-button" (click)="logout()">
            <span class="account-avatar">{{ auth.session?.username?.slice(0, 1)?.toUpperCase() }}</span>
            <span>{{ auth.session?.username }}<small>Cerrar sesión</small></span>
            <span class="account-menu">↗</span>
          </button>
        </div>
      </aside>
      <section class="page-content" id="app">
        <app-header [weather]="(state.weather$ | async) ?? undefined" (refreshWeather)="loadWeather()" (logout)="logout()"></app-header>
        <router-outlet></router-outlet>
        <footer class="page-footer"><span>OFNI — TU ARMARIO INTELIGENTE.</span><span>おふに・めーかー &nbsp; / &nbsp; HECHO PARA TI</span></footer>
      </section>
      <app-bottom-nav></app-bottom-nav>
    </div>
  `,
})
export class ShellComponent implements OnInit {
  constructor(
    readonly auth: AuthService,
    readonly state: AppStateService,
    private readonly cloths: ClothService,
    private readonly outfits: OutfitService,
    private readonly weather: WeatherService,
    private readonly router: Router,
  ) {}

  ngOnInit(): void {
    this.loadCounts();
    this.loadWeather();
  }

  private loadCounts(): void {
    this.cloths.list().subscribe({ next: page => this.state.setGarmentCount(page.totalElements), error: () => {} });
    this.outfits.list().subscribe({ next: page => this.state.setOutfitCount(page.totalElements), error: () => {} });
  }

  loadWeather(): void {
    if (!navigator.geolocation) {
      return;
    }
    navigator.geolocation.getCurrentPosition(
      position => this.weather.byCoords(position.coords.latitude, position.coords.longitude)
        .subscribe({ next: value => this.state.setWeather(value), error: () => this.state.setWeather(null) }),
      () => this.state.setWeather(null),
      { timeout: 7000 },
    );
  }

  logout(): void {
    this.auth.logout();
    this.state.reset();
    this.router.navigate(['/login']);
  }
}
