import { Component, OnDestroy, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Subscription } from 'rxjs';
import { ApiService } from '../../services/api.service';
import { HealEvent, Run, RunLog } from '../../models/api.models';

@Component({
  selector: 'app-run-detail',
  standalone: true,
  imports: [CommonModule, RouterLink],
  template: `
    <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; flex-wrap: wrap; gap: 12px;">
      <div style="display: flex; align-items: center; gap: 12px;">
        <h1 style="margin: 0; font-size: 24px;">Execução #{{ runId }}</h1>
        <span *ngIf="run" class="badge" [ngClass]="statusClass(run.status)">
          {{ run.status }}
        </span>
      </div>
      <div style="display: flex; gap: 10px;">
        <a routerLink="/runs/new" class="btn btn-primary">+ Nova execução</a>
        <a routerLink="/dashboard" class="btn btn-ghost">Voltar ao Dashboard</a>
      </div>
    </div>

    <div class="alert-error" *ngIf="errorMessage">{{ errorMessage }}</div>

    <!-- Prominent HEALED banner -->
    <div *ngIf="run?.status === 'HEALED'"
         style="background: rgba(168, 85, 247, 0.16); border: 1px solid rgba(168, 85, 247, 0.55); border-radius: 10px; padding: 14px 18px; margin-bottom: 20px;">
      <strong style="color: #d8b4fe;">AUTOCORREÇÃO APLICADA (HEALED)</strong>
      <p style="margin: 4px 0 0; font-size: 13px; color: var(--text);">
        Um ou mais seletores quebraram devido à alteração do layout do legado, foram diagnosticados pelo agente de IA, validados no DOM e corrigidos automaticamente.
      </p>
    </div>

    <!-- Summary Card -->
    <div class="card" *ngIf="run" style="margin-bottom: 20px;">
      <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(160px, 1fr)); gap: 14px;">
        <div>
          <div style="font-size: 12px; color: var(--muted);">TIPO</div>
          <strong>{{ run.type }}</strong>
        </div>
        <div>
          <div style="font-size: 12px; color: var(--muted);">CADASTRADOS</div>
          <strong>{{ run.processedEquipments }} / {{ run.totalEquipments }}</strong>
        </div>
        <div>
          <div style="font-size: 12px; color: var(--muted);">EXTRAÍDOS DA TABELA</div>
          <strong>{{ run.extractedCount }}</strong>
        </div>
        <div>
          <div style="font-size: 12px; color: var(--muted);">INÍCIO</div>
          <strong>{{ run.startedAt | date:'HH:mm:ss' }}</strong>
        </div>
        <div>
          <div style="font-size: 12px; color: var(--muted);">FIM</div>
          <strong>{{ run.finishedAt ? (run.finishedAt | date:'HH:mm:ss') : 'Em andamento...' }}</strong>
        </div>
      </div>

      <div *ngIf="run.errorMessage" class="alert-error" style="margin-top: 14px; margin-bottom: 0;">
        <strong>Motivo da falha:</strong> {{ run.errorMessage }}
      </div>
    </div>

    <!-- Live Logs via SSE -->
    <div class="card" style="margin-bottom: 20px;">
      <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px;">
        <h2 style="margin: 0; font-size: 17px;">Logs ao vivo (SSE)</h2>
        <span style="font-size: 12px; color: var(--muted);">{{ logs.length }} evento(s)</span>
      </div>

      <div style="background: #020617; border: 1px solid var(--border); border-radius: 8px; padding: 14px; max-height: 380px; overflow-y: auto; font-family: var(--mono); font-size: 12.5px;">
        <div *ngIf="logs.length === 0" style="color: var(--muted);">Aguardando eventos do robô...</div>
        <div *ngFor="let log of logs" style="padding: 3px 0; display: flex; gap: 10px;">
          <span style="color: #64748b; white-space: nowrap;">{{ log.timestamp | date:'HH:mm:ss.SSS' }}</span>
          <span [style.color]="levelColor(log.level)" style="font-weight: 700; min-width: 48px;">[{{ log.level }}]</span>
          <span style="color: #e2e8f0; word-break: break-word;">{{ log.message }}</span>
        </div>
      </div>
    </div>

    <!-- Heal Events for this run -->
    <div class="card" *ngIf="healEvents.length > 0">
      <h2 style="margin: 0 0 12px; font-size: 17px;">Eventos de Auto-Heal nesta execução</h2>
      <table class="table">
        <thead>
          <tr>
            <th>Chave</th>
            <th>Seletor Antigo &rarr; Novo</th>
            <th>Provedor</th>
            <th>Confiança</th>
            <th>Resultado</th>
            <th>Raciocínio</th>
            <th>Commit</th>
          </tr>
        </thead>
        <tbody>
          <tr *ngFor="let ev of healEvents">
            <td><code>{{ ev.selectorKey }}</code></td>
            <td>
              <code style="color: #fca5a5;">{{ ev.oldSelector }}</code>
              &rarr;
              <code style="color: #86efac;">{{ ev.newSelector }}</code>
            </td>
            <td style="text-transform: uppercase;">{{ ev.provider }}</td>
            <td>{{ (ev.confidence * 100) | number:'1.0-0' }}%</td>
            <td>
              <span class="badge" [ngClass]="ev.outcome === 'APPLIED' ? 'badge-applied' : 'badge-rejected'">
                {{ ev.outcome }}
              </span>
            </td>
            <td style="font-size: 13px; color: var(--muted);">{{ ev.reasoning }}</td>
            <td>
              <code *ngIf="ev.commitHash">{{ ev.commitHash | slice:0:8 }}</code>
              <span *ngIf="!ev.commitHash" style="color: var(--muted);">—</span>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  `
})
export class RunDetailComponent implements OnInit, OnDestroy {
  private readonly route = inject(ActivatedRoute);
  private readonly api = inject(ApiService);

  runId = 0;
  run: Run | null = null;
  logs: RunLog[] = [];
  healEvents: HealEvent[] = [];
  errorMessage = '';

  private streamSub?: Subscription;
  private seenLogIds = new Set<number>();

  ngOnInit(): void {
    this.runId = Number(this.route.snapshot.paramMap.get('id'));
    this.loadDetail(true);
  }

  ngOnDestroy(): void {
    this.streamSub?.unsubscribe();
  }

  private loadDetail(connectStream: boolean): void {
    this.api.getRunDetail(this.runId).subscribe({
      next: detail => {
        this.run = detail.run;
        this.healEvents = detail.healEvents;
        this.mergeLogs(detail.logs);
        if (connectStream && detail.run.status === 'RUNNING') {
          this.connectSse();
        }
      },
      error: err => {
        this.errorMessage = err?.error?.error ?? 'Erro ao carregar detalhes da execução.';
      }
    });
  }

  private connectSse(): void {
    this.streamSub?.unsubscribe();
    this.streamSub = this.api.streamRunLogs(this.runId).subscribe({
      next: event => {
        if (event.type === 'log') {
          this.mergeLogs([event.data]);
        } else if (event.type === 'status') {
          this.loadDetail(false);
        }
      },
      complete: () => {
        this.loadDetail(false);
      }
    });
  }

  private mergeLogs(incoming: RunLog[]): void {
    for (const log of incoming) {
      if (!this.seenLogIds.has(log.id)) {
        this.seenLogIds.add(log.id);
        this.logs.push(log);
      }
    }
  }

  statusClass(status: string): string {
    switch (status) {
      case 'SUCCESS': return 'badge-success';
      case 'HEALED': return 'badge-healed';
      case 'FAILED': return 'badge-failed';
      default: return 'badge-running';
    }
  }

  levelColor(level: string): string {
    switch (level) {
      case 'ERROR': return '#f87171';
      case 'WARN': return '#fbbf24';
      case 'HEAL': return '#c084fc';
      default: return '#38bdf8';
    }
  }
}
