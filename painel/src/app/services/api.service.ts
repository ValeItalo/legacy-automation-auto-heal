import { Injectable, NgZone, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  EquipmentItem,
  HealEvent,
  LegadoStatus,
  LlmConfig,
  LlmProviderName,
  Run,
  RunDetailResponse,
  RunLog,
  RunStatus
} from '../models/api.models';
import { AuthService } from './auth.service';

export type LogStreamEvent =
  | { type: 'log'; data: RunLog }
  | { type: 'status'; data: { runId: number; status: RunStatus } };

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);
  private readonly auth = inject(AuthService);
  private readonly zone = inject(NgZone);

  getRuns(): Observable<Run[]> {
    return this.http.get<Run[]>('/api/runs');
  }

  getRunDetail(id: number): Observable<RunDetailResponse> {
    return this.http.get<RunDetailResponse>(`/api/runs/${id}`);
  }

  createRun(equipamentos: EquipmentItem[]): Observable<Run> {
    return this.http.post<Run>('/api/runs', { equipamentos });
  }

  getHealEvents(): Observable<HealEvent[]> {
    return this.http.get<HealEvent[]>('/api/heal-events');
  }

  getLlmConfig(): Observable<LlmConfig> {
    return this.http.get<LlmConfig>('/api/config/llm');
  }

  updateLlmConfig(payload: { provider?: LlmProviderName; autoHealEnabled?: boolean }): Observable<LlmConfig> {
    return this.http.put<LlmConfig>('/api/config/llm', payload);
  }

  getLegadoStatus(): Observable<LegadoStatus> {
    return this.http.get<LegadoStatus>('/api/legado/status');
  }

  quebrarLegado(): Observable<LegadoStatus> {
    return this.http.post<LegadoStatus>('/api/legado/quebrar', {});
  }

  restaurarLegado(): Observable<LegadoStatus> {
    return this.http.post<LegadoStatus>('/api/legado/restaurar', {});
  }

  streamRunLogs(runId: number): Observable<LogStreamEvent> {
    return new Observable<LogStreamEvent>(observer => {
      const token = this.auth.getToken() ?? '';
      const url = `/api/runs/${runId}/logs/stream?token=${encodeURIComponent(token)}`;
      const eventSource = new EventSource(url);

      eventSource.addEventListener('log', (event: MessageEvent) => {
        this.zone.run(() => {
          observer.next({ type: 'log', data: JSON.parse(event.data) as RunLog });
        });
      });

      eventSource.addEventListener('status', (event: MessageEvent) => {
        this.zone.run(() => {
          observer.next({
            type: 'status',
            data: JSON.parse(event.data) as { runId: number; status: RunStatus }
          });
          eventSource.close();
          observer.complete();
        });
      });

      eventSource.onerror = () => {
        this.zone.run(() => {
          eventSource.close();
          observer.complete();
        });
      };

      return () => {
        eventSource.close();
      };
    });
  }
}
