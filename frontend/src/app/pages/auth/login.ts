import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  template: `
    <main class="login-page">
      <section class="login-cover" aria-label="OFNI, armario inteligente">
        <div class="cover-masthead"><span>OFNI</span><span class="cover-issue">TU ARMARIO, OTRA MIRADA</span></div>
        <div class="cover-art"><div class="cover-photo"></div><div class="cover-red-disc"></div><p class="cover-japanese" aria-hidden="true">今日<br>の<br>装い</p><div class="cover-caption"><span>VESTIR<br>CON INTENCIÓN</span><span>ARMARIO INTELIGENTE<br>HECHO PARA TI</span></div></div>
        <div class="cover-footer"><span>MENOS RUIDO. MÁS ESTILO.</span><span>おふに — COLOMBIA</span></div>
      </section>
      <section class="login-panel">
        <div class="login-topline"><span class="brand-lockup"><span class="brand-stamp">お</span> OFNI</span><span class="edition-label">TU ARMARIO INTELIGENTE</span></div>
        <div class="login-copy"><p class="eyebrow"><span class="red-dot"></span> ROPA QUE TRABAJA CONTIGO</p><h1>Abre tu<br><em>armario.</em></h1><p class="login-intro">Organiza lo que tienes, descubre nuevas combinaciones y sal con una idea clara de qué ponerte.</p></div>
        <form class="login-form" [formGroup]="form" (ngSubmit)="submit()">
          <div class="auth-tabs" role="tablist" aria-label="Acceso a OFNI">
            <button type="button" role="tab" [attr.aria-selected]="true" class="active">Iniciar sesión</button>
            <a type="button" role="tab" routerLink="/register">Crear cuenta</a>
          </div>
          <label class="field-label" for="username">Usuario</label>
          <input id="username" formControlName="username" autocomplete="username" placeholder="Tu usuario">
          <label class="field-label" for="password">Contraseña</label>
          <input id="password" type="password" formControlName="password" autocomplete="current-password" placeholder="Al menos 6 caracteres">
          <p class="form-error" *ngIf="error" role="alert">{{ error }}</p>
          <button class="button-primary login-submit" type="submit" [disabled]="busy || form.invalid">
            <span>{{ busy ? 'Un momento…' : 'Entrar a mi armario' }}</span><span aria-hidden="true">↗</span>
          </button>
        </form>
        <div class="login-note"><span>PRIVADO POR DISEÑO</span><span>TUS PRENDAS, TUS DECISIONES.</span></div>
      </section>
    </main>
  `,
})
export class LoginPage {
  busy = false;
  error = '';
  private readonly fb = inject(FormBuilder);
  readonly form = this.fb.nonNullable.group({
    username: ['', [Validators.required]],
    password: ['', [Validators.required]],
  });

  constructor(
    private readonly auth: AuthService,
    private readonly router: Router,
  ) {}

  submit(): void {
    if (this.form.invalid) {
      this.error = 'Escribe tu usuario y contraseña para continuar.';
      return;
    }
    this.busy = true;
    this.error = '';
    const { username, password } = this.form.getRawValue();
    this.auth.login({ username: username.trim(), password }).subscribe({
      next: () => this.router.navigate(['/home']),
      error: err => { this.busy = false; this.error = this.message(err); },
    });
  }

  private message(err: unknown): string {
    const e = err as { error?: { detail?: string; message?: string } };
    return e?.error?.detail ?? e?.error?.message ?? 'No pudimos validar tus datos. Revísalos e inténtalo de nuevo.';
  }
}
