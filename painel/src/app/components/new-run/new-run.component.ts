import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ApiService } from '../../services/api.service';
import { EquipmentItem } from '../../models/api.models';

@Component({
  selector: 'app-new-run',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  template: `
    <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; flex-wrap: wrap; gap: 12px;">
      <div>
        <h1 style="margin: 0; font-size: 24px;">Nova Execução do Robô</h1>
        <p style="margin: 4px 0 0; color: var(--muted); font-size: 14px;">
          Informe um ou mais equipamentos de rede para o Playwright cadastrar no sistema legado.
        </p>
      </div>
      <div style="display: flex; gap: 10px;">
        <button type="button" class="btn btn-ghost" (click)="fillDemoSample()">Preencher exemplo</button>
        <a routerLink="/dashboard" class="btn btn-ghost">Voltar</a>
      </div>
    </div>

    <div class="alert-error" *ngIf="errorMessage">{{ errorMessage }}</div>

    <form (ngSubmit)="executeRobot()">
      <div class="card" *ngFor="let item of equipamentos; let i = index" style="margin-bottom: 16px;">
        <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 14px;">
          <strong>Equipamento #{{ i + 1 }}</strong>
          <button type="button" class="btn btn-danger" *ngIf="equipamentos.length > 1" (click)="removeRow(i)">
            Remover
          </button>
        </div>

        <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 12px;">
          <div>
            <label style="display: block; font-size: 12px; color: var(--muted); margin-bottom: 4px;">Hostname *</label>
            <input type="text" [name]="'hostname_' + i" [(ngModel)]="item.hostname" placeholder="sw-core-01" required />
          </div>
          <div>
            <label style="display: block; font-size: 12px; color: var(--muted); margin-bottom: 4px;">Endereço IP *</label>
            <input type="text" [name]="'ip_' + i" [(ngModel)]="item.ip" placeholder="10.0.0.10" required />
          </div>
          <div>
            <label style="display: block; font-size: 12px; color: var(--muted); margin-bottom: 4px;">Modelo *</label>
            <input type="text" [name]="'modelo_' + i" [(ngModel)]="item.modelo" placeholder="Cisco Catalyst 9300" required />
          </div>
          <div>
            <label style="display: block; font-size: 12px; color: var(--muted); margin-bottom: 4px;">Localização *</label>
            <input type="text" [name]="'localizacao_' + i" [(ngModel)]="item.localizacao" placeholder="DC-SP-Rack04" required />
          </div>
          <div>
            <label style="display: block; font-size: 12px; color: var(--muted); margin-bottom: 4px;">Status</label>
            <select [name]="'status_' + i" [(ngModel)]="item.status">
              <option value="ATIVO">ATIVO</option>
              <option value="INATIVO">INATIVO</option>
              <option value="MANUTENCAO">MANUTENCAO</option>
            </select>
          </div>
        </div>
      </div>

      <div style="display: flex; justify-content: space-between; align-items: center; gap: 12px;">
        <button type="button" class="btn btn-ghost" (click)="addRow()">+ Adicionar equipamento</button>
        <button type="submit" class="btn btn-primary" [disabled]="submitting">
          {{ submitting ? 'Disparando robô...' : 'Executar robô' }}
        </button>
      </div>
    </form>
  `
})
export class NewRunComponent {
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);

  equipamentos: EquipmentItem[] = [this.createEmptyItem()];
  submitting = false;
  errorMessage = '';

  addRow(): void {
    this.equipamentos.push(this.createEmptyItem());
  }

  removeRow(index: number): void {
    this.equipamentos.splice(index, 1);
  }

  fillDemoSample(): void {
    const suffix = Math.floor(100 + Math.random() * 899);
    const octet = Math.floor(20 + Math.random() * 200);
    this.equipamentos = [
      {
        hostname: `sw-core-${suffix}`,
        ip: `10.10.0.${octet}`,
        modelo: 'Cisco Catalyst 9300',
        localizacao: 'DC-SP-Rack04',
        status: 'ATIVO'
      },
      {
        hostname: `rt-edge-${suffix}`,
        ip: `10.10.0.${octet + 1}`,
        modelo: 'Juniper MX204',
        localizacao: 'POP-RJ-02',
        status: 'MANUTENCAO'
      }
    ];
  }

  executeRobot(): void {
    this.errorMessage = '';
    this.submitting = true;
    this.api.createRun(this.equipamentos).subscribe({
      next: run => {
        this.submitting = false;
        void this.router.navigate(['/runs', run.id]);
      },
      error: err => {
        this.submitting = false;
        this.errorMessage = err?.error?.error ?? 'Erro ao iniciar execução do robô.';
      }
    });
  }

  private createEmptyItem(): EquipmentItem {
    return {
      hostname: '',
      ip: '',
      modelo: '',
      localizacao: '',
      status: 'ATIVO'
    };
  }
}
