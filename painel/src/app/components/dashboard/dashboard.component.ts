import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../services/api.service';
import { LegadoStatus, LlmConfig, LlmProviderName, Run } from '../../models/api.models';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, RouterLink],
  template: `
    <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; flex-wrap: wrap; gap: 12px;">
      <div>
        <h1 style="margin: 0; font-size: 24px;">Dashboard Operacional</h1>
        <p style="margin: 4px 0 0; color: var(--muted); font-size: 14px;">
          Monitore o sistema legado, controle a demonstração e acompanhe execuções recentes.
        </p>
      </div>
      <div style="display: flex; gap: 10px;">
        <button class="btn btn-ghost" (click)="refreshAll()">Atualizar</button>
        <a routerLink="/runs/new" class="btn btn-primary">+ Nova execução</a>
      </div>
    </div>

    <div class="alert-error" *ngIf="errorMessage">{{ errorMessage }}</div>

    <!-- Status Cards + Demo Controls -->
    <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(290px, 1fr)); gap: 16px; margin-bottom: 24px;">
      <div class="card">
        <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px;">
          <span style="color: var(--muted); font-size: 13px; font-weight: 600;">SISTEMA LEGADO</span>
          <span *ngIf="legadoStatus" class="badge" [ngClass]="legadoStatus.broken ? 'badge-broken' : 'badge-normal'">
            {{ legadoStatus.mode }}
          </span>
        </div>
        <p style="margin: 0 0 16px; font-size: 13px; color: var(--muted);">
          Simule uma quebra inesperada no HTML do legado (novos IDs, texto do botão e ordem dos campos).
        </p>
        <div style="display: flex; gap: 10px; flex-wrap: wrap;">
          <button class="btn btn-danger" (click)="quebrarLegado()" [disabled]="busyDemo">
            Quebrar legado
          </button>
          <button class="btn btn-success" (click)="restaurarLegado()" [disabled]="busyDemo">
            Restaurar legado
          </button>
        </div>
      </div>

      <div class="card">
        <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px;">
          <span style="color: var(--muted); font-size: 13px; font-weight: 600;">AGENTE DE IA (AUTO-HEAL)</span>
          <span *ngIf="llmConfig" class="badge" [ngClass]="llmConfig.autoHealEnabled ? 'badge-healed' : 'badge-failed'">
            {{ llmConfig.autoHealEnabled ? 'AUTO-HEAL ATIVO' : 'AUTO-HEAL DESLIGADO' }}
          </span>
        </div>

        <div *ngIf="llmConfig" style="display: flex; flex-direction: column; gap: 12px;">
          <div style="display: flex; align-items: center; justify-content: space-between;">
            <span style="font-size: 13px; color: var(--muted);">Provedor ativo:</span>
            <strong style="text-transform: uppercase;">{{ llmConfig.provider }}</strong>
          </div>
          <div style="display: flex; gap: 8px; flex-wrap: wrap;">
            <button class="btn"
                    [ngClass]="llmConfig.provider === 'gemini' ? 'btn-primary' : 'btn-ghost'"
                    (click)="switchProvider('gemini')">
              Gemini
            </button>
            <button class="btn"
                    [ngClass]="llmConfig.provider === 'ollama' ? 'btn-primary' : 'btn-ghost'"
                    (click)="switchProvider('ollama')">
              Ollama (Local)
            </button>
            <button class="btn btn-ghost" (click)="toggleAutoHeal()">
              {{ llmConfig.autoHealEnabled ? 'Desligar Auto-Heal' : 'Ligar Auto-Heal' }}
            </button>
          </div>
          <div style="font-size: 12px; color: var(--muted);">
            Git Patch Mode: <code>{{ llmConfig.gitMode }}</code> · Confiança mínima: <code>{{ (llmConfig.minConfidence * 100) | number:'1.0-0' }}%</code>
          </div>
        </div>
      </div>
    </div>

    <!-- Recent Runs -->
    <div class="card">
      <h2 style="margin: 0 0 14px; font-size: 18px;">Últimas execuções</h2>

      <div *ngIf="runs.length === 0" style="color: var(--muted); padding: 16px 0;">
        Nenhuma execução registrada ainda. Clique em <strong>+ Nova execução</strong> para rodar o robô.
      </div>

      <table class="table" *ngIf="runs.length > 0">
        <thead>
          <tr>
            <th>#</th>
            <th>Status</th>
            <th>Equipamentos</th>
            <th>Extraídos</th>
            <th>Início</th>
            <th>Ações</th>
          </tr>
        </thead>
        <tbody>
          <tr *ngFor="let run of runs">
            <td><strong>#{{ run.id }}</strong></td>
            <td>
              <span class="badge" [ngClass]="statusClass(run.status)">{{ run.status }}</span>
            </td>
            <td>{{ run.processedEquipments }} / {{ run.totalEquipments }}</td>
            <td>{{ run.extractedCount }}</td>
            <td style="color: var(--muted);">{{ run.startedAt | date:'dd/MM/yyyy HH:mm:ss' }}</td>
            <td>
              <a [routerLink]="['/runs', run.id]">Ver detalhes &amp; logs &rarr;</a>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  `
})
export class DashboardComponent implements OnInit {
  private readonly api = inject(ApiService);

  legadoStatus: LegadoStatus | null = null;
  llmConfig: LlmConfig | null = null;
  runs: Run[] = [];
  errorMessage = '';
  busyDemo = false;

  ngOnInit(): void {
    this.refreshAll();
  }

  refreshAll(): void {
    this.errorMessage = '';
    this.api.getLegadoStatus().subscribe({
      next: status => this.legadoStatus = status,
      error: () => this.errorMessage = 'Não foi possível consultar o status do sistema legado.'
    });
    this.api.getLlmConfig().subscribe({
      next: cfg => this.llmConfig = cfg,
      error: () => this.errorMessage = 'Não foi possível carregar configuração da LLM.'
    });
    this.api.getRuns().subscribe({
      next: runs => this.runs = runs,
      error: () => this.errorMessage = 'Não foi possível carregar a lista de execuções.'
    });
  }

  quebrarLegado(): void {
    this.busyDemo = true;
    this.errorMessage = '';
    this.api.quebrarLegado().subscribe({
      next: status => {
        this.legadoStatus = status;
        this.busyDemo = false;
      },
      error: (err) => {
        this.busyDemo = false;
        this.errorMessage = err?.error?.error ?? 'Erro ao quebrar layout do legado.';
      }
    });
  }

  restaurarLegado(): void {
    this.busyDemo = true;
    this.errorMessage = '';
    this.api.restaurarLegado().subscribe({
      next: status => {
        this.legadoStatus = status;
        this.busyDemo = false;
      },
      error: (err) => {
        this.busyDemo = false;
        this.errorMessage = err?.error?.error ?? 'Erro ao restaurar layout do legado.';
      }
    });
  }

  switchProvider(provider: LlmProviderName): void {
    this.api.updateLlmConfig({ provider }).subscribe({
      next: cfg => this.llmConfig = cfg,
      error: (err) => this.errorMessage = err?.error?.error ?? 'Erro ao alterar provedor LLM.'
    });
  }

  toggleAutoHeal(): void {
    if (!this.llmConfig) {
      return;
    }
    this.api.updateLlmConfig({ autoHealEnabled: !this.llmConfig.autoHealEnabled }).subscribe({
      next: cfg => this.llmConfig = cfg,
      error: (err) => this.errorMessage = err?.error?.error ?? 'Erro ao alternar Auto-Heal.'
    });
  }

  statusClass(status: string): string {
    switch (status) {
      case 'SUCCESS': return 'badge-success';
      case 'HEALED': return 'badge-healed';
      case 'FAILED': return 'badge-failed';
      default: return 'badge-running';
    }
  }
}
