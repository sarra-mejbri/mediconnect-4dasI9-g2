import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideRouter } from '@angular/router';
import { App } from './layout/main-layout/main-layout.component';
import { routes } from './core/routing/app.routes';

describe('Navigation MediConnect', () => {
  it('ouvre les écrans de gestion et le formulaire de modification', async () => {
    TestBed.configureTestingModule({ imports: [App], providers: [provideHttpClient(), provideRouter(routes)] });
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();
    await fixture.whenStable();
    const app = fixture.componentInstance;
    app.navigate('patients');
    await fixture.whenStable();
    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).querySelector('mc-management')).not.toBeNull();
    app.openAppointment(app.store.appointments()[0]);
    app.editAppointment();
    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).querySelector('[formcontrolname="motif"]')).not.toBeNull();
    fixture.destroy();
  });
});
