import { Routes } from '@angular/router';
import { authGuard } from './guards/auth.guard';

export const routes: Routes = [
  { path: '', pathMatch: 'full', loadComponent: () => import('./pages/landing/landing').then(m => m.LandingPage) },
  { path: 'login', loadComponent: () => import('./pages/auth/login').then(m => m.LoginPage) },
  { path: 'register', loadComponent: () => import('./pages/auth/register').then(m => m.RegisterPage) },
  {
    path: '',
    loadComponent: () => import('./components/layout/shell').then(m => m.ShellComponent),
    canActivate: [authGuard],
    children: [
      { path: 'home', loadComponent: () => import('./pages/home/home').then(m => m.HomePage) },
      { path: 'closet', loadComponent: () => import('./pages/closet/closet').then(m => m.ClosetPage) },
      { path: 'outfits', loadComponent: () => import('./pages/outfits/outfits').then(m => m.OutfitsPage) },
    ],
  },
  { path: '**', redirectTo: 'home' },
];
