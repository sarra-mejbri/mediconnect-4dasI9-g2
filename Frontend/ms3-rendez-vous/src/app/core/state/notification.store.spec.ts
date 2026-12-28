import { TestBed } from '@angular/core/testing';
import { NotificationStore, notificationTitle, validEmail } from './notification.store';
import { DemoDataService } from '../data/demo-data.service';

describe('Centre de notifications', () => {
  it('valide une adresse', () => {
    expect(validEmail('patient@example.org')).toBe(true);
    expect(validEmail('patient')).toBe(false);
  });
  it('marque les événements locaux comme lus', () => {
    TestBed.configureTestingModule({});
    const store = TestBed.inject(NotificationStore);
    expect(store.unread()).toBeGreaterThan(0);
    store.markRead();
    expect(store.unread()).toBe(0);
    TestBed.inject(DemoDataService).notify(1, 'MODIFICATION');
    expect(store.unread()).toBe(1);
    expect(notificationTitle('CONFIRMATION')).toBe('Rendez-vous confirmé');
  });
});
