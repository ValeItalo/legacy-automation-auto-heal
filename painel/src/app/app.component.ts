import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './services/auth.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <header *ngIf="auth.isAuthenticated()"
            style="background: var(--surface); border-bottom: 1px solid var(--border); padding: 12px 24px; display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 12px;">
      <div style="display: flex; align-items: center; gap: 24px;">
        <a routerLink="/dashboard" style="font-weight: 800; font-size: 16px; color: var(--text); text-decoration: none;">
          Legacy Automation <span style="color: var(--heal);">Auto-Heal</span>
        </a>
        <nav style="display: flex; gap: 16px; font-size: 14px;">
          <a routerLink="/dashboard" routerLinkActive="active-link" style="color: var(--muted);">Dashboard</a>
          <a routerLink="/runs/new" routerLinkActive="active-link" style="color: var(--muted);">Nova Execução</a>
          <a routerLink="/heal-events" routerLinkActive="active-link" style="color: var(--muted);">Heal Events</a>
        </nav>
      </div>
      <div style="display: flex; align-items: center; gap: 12px;">
        <span style="font-size: 13px; color: var(--muted);">{{ auth.getUsername() }}</span>
        <button class="btn btn-ghost" (click)="logout()">Sair</button>
      </div>
    </header>

    <main [style.max-width]="auth.isAuthenticated() ? '1180px' : 'none'"
          [style.margin]="auth.isAuthenticated() ? '28px auto' : '0'"
          [style.padding]="auth.isAuthenticated() ? '0 20px' : '0'">
      <router-outlet></router-outlet>
    </main>
  `,
  styles: [`
    .active-link {
      color: var(--primary) !important;
      font-weight: 700;
    }
  `]
})
export class AppComponent {
  readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  logout(): void {
    this.auth.logout();
    void this.router.navigate(['/login']);
  }
}
