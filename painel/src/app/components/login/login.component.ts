import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div style="min-height: 100vh; display: flex; align-items: center; justify-content: center; padding: 24px;">
      <div class="card" style="width: 100%; max-width: 400px;">
        <div style="margin-bottom: 20px;">
          <span class="badge badge-healed" style="margin-bottom: 10px;">RPA + AI Auto-Heal</span>
          <h1 style="margin: 6px 0 4px; font-size: 22px;">Legacy Automation Auto-Heal</h1>
          <p style="margin: 0; color: var(--muted); font-size: 13px;">Acesse o painel de controle do robô Playwright</p>
        </div>

        <div class="alert-error" *ngIf="errorMessage">{{ errorMessage }}</div>

        <form (ngSubmit)="submit()">
          <div style="margin-bottom: 14px;">
            <label style="display: block; font-size: 13px; color: var(--muted); margin-bottom: 6px;">Usuário</label>
            <input type="text" name="username" [(ngModel)]="username" required autocomplete="username" />
          </div>
          <div style="margin-bottom: 20px;">
            <label style="display: block; font-size: 13px; color: var(--muted); margin-bottom: 6px;">Senha</label>
            <input type="password" name="password" [(ngModel)]="password" required autocomplete="current-password" />
          </div>
          <button type="submit" class="btn btn-primary" style="width: 100%;" [disabled]="loading">
            {{ loading ? 'Autenticando...' : 'Entrar no painel' }}
          </button>
        </form>
      </div>
    </div>
  `
})
export class LoginComponent {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  username = 'admin';
  password = '';
  loading = false;
  errorMessage = '';

  submit(): void {
    this.errorMessage = '';
    this.loading = true;
    this.auth.login(this.username, this.password).subscribe({
      next: () => {
        this.loading = false;
        void this.router.navigate(['/dashboard']);
      },
      error: (err) => {
        this.loading = false;
        this.errorMessage = err?.error?.error ?? 'Falha ao autenticar. Verifique usuário e senha.';
      }
    });
  }
}
