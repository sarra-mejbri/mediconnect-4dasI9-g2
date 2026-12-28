import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { vi } from 'vitest';
import { TeleconsultationComponent } from './teleconsultation.component';

describe('Aperçu vidéo', () => {
  it('arrête la caméra à la fermeture du composant', async () => {
    const original = Object.getOwnPropertyDescriptor(navigator, 'mediaDevices');
    const stop = vi.fn();
    Object.defineProperty(navigator, 'mediaDevices', { configurable: true, value: {
      getUserMedia: vi.fn(async () => ({ getTracks: () => [{ stop }] })),
    } });
    try {
      TestBed.configureTestingModule({ imports: [TeleconsultationComponent], providers: [provideHttpClient()] });
      const fixture = TestBed.createComponent(TeleconsultationComponent);
      fixture.detectChanges();
      await fixture.componentInstance.toggleCamera();
      expect(fixture.componentInstance.cameraOn()).toBe(true);
      fixture.destroy();
      expect(stop).toHaveBeenCalled();
    } finally {
      if (original) Object.defineProperty(navigator, 'mediaDevices', original);
      else Reflect.deleteProperty(navigator, 'mediaDevices');
    }
  });
});
