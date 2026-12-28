import { TestBed } from '@angular/core/testing';
import { AgendaStore } from './agenda.store';

describe('AgendaStore en démonstration', () => {
  let store: AgendaStore;
  beforeEach(() => { TestBed.configureTestingModule({}); store = TestBed.inject(AgendaStore); });
  it('réserve un créneau et le retire des disponibilités', async () => {
    const slot = store.available()[0];
    const count = store.appointments().length;
    expect(await store.reserve(slot.id, 'patient-1', 'Suivi')).toBe(true);
    expect(store.appointments()).toHaveLength(count + 1);
    expect(store.available().some(s => s.id === slot.id)).toBe(false);
  });
  it('libère le créneau après annulation', async () => {
    const a = store.appointments()[0];
    expect(await store.changeAppointment(a.id, 'cancel')).toBe(true);
    expect(store.slots().find(s => s.id === a.creneauId)?.disponible).toBe(true);
  });
  it('modifie le motif et le créneau', async () => {
    const a = store.appointments()[0], slot = store.available()[0];
    expect(await store.updateAppointment(a.id, 'Suivi modifié', slot.id)).toBe(true);
    expect(store.appointments()[0].creneauId).toBe(slot.id);
    expect(store.appointments()[0].motif).toBe('Suivi modifié');
  });
});
