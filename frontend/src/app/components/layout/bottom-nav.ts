import { CommonModule } from '@angular/common';
import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';

@Component({
  selector: 'app-bottom-nav',
  standalone: true,
  imports: [CommonModule, RouterLink, RouterLinkActive],
  template: `
    <nav class="bottom-dock" aria-label="Navegación principal">
      <a routerLink="/home" routerLinkActive="selected"><span>◉</span><small>Mi día</small></a>
      <a routerLink="/closet" routerLinkActive="selected"><span>▤</span><small>Prendas</small></a>
      <a routerLink="/outfits" routerLinkActive="selected"><span>✳</span><small>Looks</small></a>
      <a routerLink="/closet" [queryParams]="{ add: 1 }"><span class="dock-add">＋</span><small>Añadir</small></a>
    </nav>
  `,
})
export class BottomNavComponent {}
