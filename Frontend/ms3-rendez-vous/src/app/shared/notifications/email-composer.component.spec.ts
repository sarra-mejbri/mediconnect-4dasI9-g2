import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { EmailComposerComponent } from './email-composer.component';

describe('Envoi e-mail', () => {
  it('transmet une adresse ESPRIT au service après validation', async () => {
    TestBed.configureTestingModule({
      imports: [EmailComposerComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    const component = TestBed.createComponent(EmailComposerComponent).componentInstance;
    const http = TestBed.inject(HttpTestingController);
    http.expectOne('/mail-api/status').flush({ configured: true });
    await Promise.resolve();
    component.form.controls.to.setValue('test@esprit.tn');
    const sending = component.send();
    const request = http.expectOne('/mail-api/send');
    expect(request.request.body.to).toBe('test@esprit.tn');
    request.flush({ accepted: true });
    await sending;
    expect(component.feedback()).toContain('accepté');
    http.verify();
  });
});
