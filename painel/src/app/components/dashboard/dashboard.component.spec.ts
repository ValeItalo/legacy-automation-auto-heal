import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { DashboardComponent } from './dashboard.component';
import { ApiService } from '../../services/api.service';

describe('DashboardComponent', () => {
  let apiSpy: jasmine.SpyObj<ApiService>;

  beforeEach(async () => {
    apiSpy = jasmine.createSpyObj<ApiService>('ApiService', [
      'getLegadoStatus',
      'getLlmConfig',
      'getRuns',
      'quebrarLegado',
      'restaurarLegado',
      'updateLlmConfig'
    ]);

    apiSpy.getLegadoStatus.and.returnValue(of({ broken: false, mode: 'NORMAL', online: true }));
    apiSpy.getLlmConfig.and.returnValue(of({ provider: 'gemini', autoHealEnabled: true, gitMode: 'commit', minConfidence: 0.7 }));
    apiSpy.getRuns.and.returnValue(of([]));
    apiSpy.quebrarLegado.and.returnValue(of({ broken: true, mode: 'QUEBRADO', online: true }));

    await TestBed.configureTestingModule({
      imports: [DashboardComponent],
      providers: [
        provideRouter([]),
        { provide: ApiService, useValue: apiSpy }
      ]
    }).compileComponents();
  });

  it('should render normal legado status and allow breaking legado', () => {
    const fixture = TestBed.createComponent(DashboardComponent);
    fixture.detectChanges();

    const text = fixture.nativeElement.textContent;
    expect(text).toContain('NORMAL');
    expect(text).toContain('gemini');

    fixture.componentInstance.quebrarLegado();
    fixture.detectChanges();

    expect(apiSpy.quebrarLegado).toHaveBeenCalled();
    expect(fixture.componentInstance.legadoStatus?.broken).toBeTrue();
  });
});
