import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { AgendaStore } from '../../../core/state/agenda.store';
import { IntakeComponent } from './intake.component';

describe('Assistant symptômes', () => {
  it('bloque le choix de créneau et affiche l’alerte si un signe est déclaré', async () => {
    const store = {
      mode: signal<'offline' | 'live'>('live'),
      doctors: signal([]),
      available: signal([]),
    } as unknown as AgendaStore;
    await TestBed.configureTestingModule({
      imports: [IntakeComponent],
      providers: [{ provide: AgendaStore, useValue: store }],
    }).compileComponents();
    const fixture = TestBed.createComponent(IntakeComponent);
    fixture.componentInstance.description.set('J’ai une douleur thoracique depuis une heure.');
    fixture.componentInstance.urgency.set('no');
    await fixture.componentInstance.analyze();
    fixture.detectChanges();
    const alert = (fixture.nativeElement as HTMLElement).querySelector('[role="alert"]');
    expect(alert?.textContent).toContain('Une aide médicale rapide');
    expect(fixture.componentInstance.stage()).toBe('urgent');
  });
});
