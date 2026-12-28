import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { ManagementComponent } from './management.component';
import { DemoDataService } from '../../core/data/demo-data.service';

describe('Gestion locale', () => {
  it('ajoute un patient, filtre la liste puis le désactive', () => {
    TestBed.configureTestingModule({ imports: [ManagementComponent], providers: [provideHttpClient()] });
    const fixture = TestBed.createComponent(ManagementComponent);
    fixture.componentRef.setInput('kind', 'patients');
    fixture.detectChanges();
    const component = fixture.componentInstance;
    component.open('edit');
    component.form.setValue({ nom: 'Patient exemple', email: 'patient@example.org', actif: 'true' });
    component.save();
    component.search.set('Patient exemple');
    expect(component.rows()).toHaveLength(1);
    component.open('delete', component.rows()[0]);
    component.remove();
    expect(TestBed.inject(DemoDataService).patients.items().find(p => p.nom === 'Patient exemple')?.actif).toBe(false);
    fixture.destroy();
  });
});
