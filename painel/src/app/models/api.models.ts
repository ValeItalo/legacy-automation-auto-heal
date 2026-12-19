export type RunStatus = 'RUNNING' | 'SUCCESS' | 'FAILED' | 'HEALED';
export type LogLevel = 'INFO' | 'WARN' | 'ERROR' | 'HEAL';
export type HealOutcome = 'APPLIED' | 'REJECTED';
export type LlmProviderName = 'gemini' | 'ollama';

export interface LoginResponse {
  token: string;
  username: string;
}

export interface EquipmentItem {
  hostname: string;
  ip: string;
  modelo: string;
  localizacao: string;
  status: 'ATIVO' | 'INATIVO' | 'MANUTENCAO';
}

export interface Run {
  id: number;
  type: string;
  status: RunStatus;
  startedAt: string;
  finishedAt: string | null;
  totalEquipments: number;
  processedEquipments: number;
  extractedCount: number;
  errorMessage: string | null;
}

export interface RunLog {
  id: number;
  runId: number;
  timestamp: string;
  level: LogLevel;
  message: string;
}

export interface HealEvent {
  id: number;
  runId: number;
  selectorKey: string;
  oldSelector: string;
  newSelector: string;
  provider: string;
  confidence: number;
  reasoning: string;
  outcome: HealOutcome;
  commitHash: string | null;
  branchName: string | null;
  prUrl: string | null;
  createdAt: string;
}

export interface RunDetailResponse {
  run: Run;
  logs: RunLog[];
  healEvents: HealEvent[];
}

export interface LlmConfig {
  provider: LlmProviderName;
  autoHealEnabled: boolean;
  gitMode: string;
  minConfidence: number;
}

export interface LegadoStatus {
  broken: boolean;
  mode: 'NORMAL' | 'QUEBRADO';
  online: boolean;
}
