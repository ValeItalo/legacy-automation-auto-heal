import { TestBed } from '@angular/core/testing';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { ApiService } from './api.service';

describe('ApiService', () => {
  let service: ApiService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(ApiService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('should fetch runs and switch LLM provider', () => {
    service.getRuns().subscribe(runs => {
      expect(runs.length).toBe(1);
      expect(runs[0].status).toBe('HEALED');
    });

    const runsReq = httpMock.expectOne('/api/runs');
    expect(runsReq.request.method).toBe('GET');
    runsReq.flush([{
      id: 1,
      type: 'CADASTRO_EQUIPAMENTOS',
      status: 'HEALED',
      startedAt: '2026-12-19T00:00:00Z',
      finishedAt: '2026-12-19T00:00:05Z',
      totalEquipments: 1,
      processedEquipments: 1,
      extractedCount: 1,
      errorMessage: null
    }]);

    service.updateLlmConfig({ provider: 'ollama', autoHealEnabled: true }).subscribe(cfg => {
      expect(cfg.provider).toBe('ollama');
      expect(cfg.autoHealEnabled).toBeTrue();
    });

    const cfgReq = httpMock.expectOne('/api/config/llm');
    expect(cfgReq.request.method).toBe('PUT');
    cfgReq.flush({ provider: 'ollama', autoHealEnabled: true, gitMode: 'commit', minConfidence: 0.7 });
  });
});
