import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../services/api.service';
import { HealEvent } from '../../models/api.models';

@Component({
  selector: 'app-heal-events',
  standalone: true,
  imports: [CommonModule, RouterLink],
  template: `
    <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px;">
      <div>
        <h1 style="margin: 0; font-size: 24px;">Histórico de Auto-Heal</h1>
        <p style="margin: 4px 0 0; color: var(--muted); font-size: 14px;">
          Diagnósticos realizados pelo agente de IA, validação de seletores e commits gerados em branch.
        </p>
      </div>
      <button class="btn btn-ghost" (click)="load()">Atualizar</button>
    </div>

    <div class="alert-error" *ngIf="errorMessage">{{ errorMessage }}</div>

    <div class="card">
      <div *ngIf="events.length === 0" style="color: var(--muted); padding: 16px 0;">
        Nenhum evento de auto-heal registrado ainda. Quebre o legado e execute o robô com o Auto-Heal ativo!
      </div>

      <table class="table" *ngIf="events.length > 0">
        <thead>
          <tr>
            <th>Run</th>
            <th>Seletor</th>
            <th>Antigo &rarr; Novo</th>
            <th>Provedor</th>
            <th>Confiança</th>
            <th>Resultado</th>
            <th>Raciocínio da IA</th>
            <th>Git / PR</th>
          </tr>
        </thead>
        <tbody>
          <tr *ngFor="let ev of events">
            <td><a [routerLink]="['/runs', ev.runId]">#{{ ev.runId }}</a></td>
            <td><code>{{ ev.selectorKey }}</code></td>
            <td>
              <code style="color: #fca5a5;">{{ ev.oldSelector }}</code>
              &rarr;
              <code style="color: #86efac;">{{ ev.newSelector }}</code>
            </td>
            <td style="text-transform: uppercase;">{{ ev.provider }}</td>
            <td><strong>{{ (ev.confidence * 100) | number:'1.0-0' }}%</strong></td>
            <td>
              <span class="badge" [ngClass]="ev.outcome === 'APPLIED' ? 'badge-applied' : 'badge-rejected'">
                {{ ev.outcome }}
              </span>
            </td>
            <td style="font-size: 13px; color: var(--muted); max-width: 300px;">{{ ev.reasoning }}</td>
            <td style="font-size: 12px;">
              <div *ngIf="ev.commitHash">
                Commit: <code>{{ ev.commitHash | slice:0:8 }}</code>
              </div>
              <div *ngIf="ev.branchName" style="color: var(--muted); margin-top: 3px;">
                Branch: <code>{{ ev.branchName }}</code>
              </div>
              <div *ngIf="ev.prUrl" style="margin-top: 3px;">
                <a [href]="ev.prUrl" target="_blank" rel="noopener">Abrir PR &nearr;</a>
              </div>
              <span *ngIf="!ev.commitHash && !ev.branchName" style="color: var(--muted);">—</span>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  `
})
export class HealEventsComponent implements OnInit {
  private readonly api = inject(ApiService);

  events: HealEvent[] = [];
  errorMessage = '';

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.errorMessage = '';
    this.api.getHealEvents().subscribe({
      next: events => this.events = events,
      error: () => this.errorMessage = 'Erro ao carregar eventos de auto-heal.'
    });
  }
}
