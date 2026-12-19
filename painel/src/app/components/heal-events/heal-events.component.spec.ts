import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { HealEventsComponent } from './heal-events.component';
import { ApiService } from '../../services/api.service';

describe('HealEventsComponent', () => {
  it('should render selector diff, confidence, reasoning, and commit hash', async () => {
    const apiSpy = jasmine.createSpyObj<ApiService>('ApiService', ['getHealEvents']);
    apiSpy.getHealEvents.and.returnValue(of([{
      id: 1,
      runId: 42,
      selectorKey: 'form.hostname',
      oldSelector: '#hostname',
      newSelector: '#campo_host_02',
      provider: 'gemini',
      confidence: 0.96,
      reasoning: 'Field ID changed to campo_host_02 matching Hostname label.',
      outcome: 'APPLIED',
      commitHash: 'abc1234',
      branchName: 'autoheal/form-hostname-20261219',
      prUrl: null,
      createdAt: '2026-12-19T00:00:00Z'
    }]));

    await TestBed.configureTestingModule({
      imports: [HealEventsComponent],
      providers: [
        provideRouter([]),
        { provide: ApiService, useValue: apiSpy }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(HealEventsComponent);
    fixture.detectChanges();

    const text = fixture.nativeElement.textContent;
    expect(text).toContain('#hostname');
    expect(text).toContain('#campo_host_02');
    expect(text).toContain('96%');
    expect(text).toContain('abc1234');
  });
});
