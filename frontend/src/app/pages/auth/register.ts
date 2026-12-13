import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-register',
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
        <div class="login-copy"><p class="eyebrow"><span class="red-dot"></span> ROPA QUE TRABAJA CONTIGO</p><h1>Crea tu<br><em>cuenta.</em></h1><p class="login-intro">Empieza a organizar tu armario y a recibir combinaciones hechas con tus propias prendas.</p></div>
        <form class="login-form" [formGroup]="form" (ngSubmit)="submit()">
          <div class="auth-tabs" role="tablist" aria-label="Acceso a OFNI">
            <a type="button" role="tab" routerLink="/login">Iniciar sesión</a>
            <button type="button" role="tab" [attr.aria-selected]="true" class="active">Crear cuenta</button>
          </div>
          <label class="field-label" for="username">Usuario</label>
          <input id="username" formControlName="username" autocomplete="username" placeholder="Tu usuario">
          <label class="field-label" for="email">Correo electrónico</label>
          <input id="email" type="email" formControlName="email" autocomplete="email" placeholder="hola@ejemplo.com">
          <label class="field-label" for="password">Contraseña</label>
          <input id="password" type="password" formControlName="password" autocomplete="new-password" placeholder="Tu contraseña" aria-describedby="password-hint">
          <p class="field-hint" id="password-hint">Usa al menos 6 caracteres.</p>
          <p class="form-error" *ngIf="error" role="alert">{{ error }}</p>
          <button class="button-primary login-submit" type="submit" [disabled]="busy || form.invalid">
            <span>{{ busy ? 'Un momento…' : 'Crear mi cuenta' }}</span><span aria-hidden="true">↗</span>
          </button>
        </form>
        <div class="login-note"><span>PRIVADO POR DISEÑO</span><span>TUS PRENDAS, TUS DECISIONES.</span></div>
      </section>
    </main>
  `,
})
export class RegisterPage {
  busy = false;
  error = '';
  private readonly fb = inject(FormBuilder);
  readonly form = this.fb.nonNullable.group({
    username: ['', [Validators.required]],
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(6)]],
  });

  constructor(
    private readonly auth: AuthService,
    private readonly router: Router,
  ) {}

  submit(): void {
    if (this.form.invalid) {
      this.error = 'Completa usuario, correo y una contraseña de al menos 6 caracteres.';
      return;
    }
    this.busy = true;
    this.error = '';
    const { username, email, password } = this.form.getRawValue();
    this.auth.register({ username: username.trim(), email: email.trim(), password }).subscribe({
      next: () => this.router.navigate(['/home']),
      error: err => { this.busy = false; this.error = this.message(err); },
    });
  }

  private message(err: unknown): string {
    const e = err as { error?: { detail?: string; message?: string } };
    return e?.error?.detail ?? e?.error?.message ?? 'No pudimos crear la cuenta. Revisa tus datos e inténtalo de nuevo.';
  }
}
