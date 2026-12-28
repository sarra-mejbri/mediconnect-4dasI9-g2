import { Component, computed, effect, inject, input, output, signal } from '@angular/core';
import { Icon } from '../../../shared/ui/icon';
import { AgendaStore, Appointment, Slot } from '../../../core/state/agenda.store';
import {
  analyzeIntake,
  buildAppointmentMotif,
  extractDuration,
  IntakeAnalysis,
  Intensity,
  matchDoctors,
  UrgencyAnswer,
} from './intake';

type IntakeStage = 'form' | 'analysis' | 'matching' | 'urgent' | 'confirmed';
export interface IntakeBookingRequest {
  slotId: number;
  specialty: string;
  motif: string;
}

@Component({
  selector: 'mc-intake',
  imports: [Icon],
  templateUrl: './intake.component.html',
  styleUrl: './intake.component.css',
})
export class IntakeComponent {
  private readonly store = inject(AgendaStore);
  readonly bookingResult = input<Appointment | null>(null);
  readonly book = output<IntakeBookingRequest>();
  readonly restart = output<void>();
  readonly stage = signal<IntakeStage>('form');
  readonly direction = signal<'forward' | 'back'>('forward');
  readonly mode = this.store.mode;
  readonly description = signal('');
  readonly duration = signal('');
  readonly details = signal('');
  readonly urgency = signal<UrgencyAnswer | null>(null);
  readonly intensity = signal<Intensity>('moderee');
  readonly canAnalyze = computed(() => this.description().trim().length >= 3 && !!this.urgency());
  readonly analysis = signal<IntakeAnalysis | null>(null);
  readonly rankedMatches = computed(() => {
    const result = this.analysis();
    return result ? matchDoctors(result, this.store.doctors(), this.store.available()) : [];
  });
  readonly specialtyDoctors = computed(() => this.rankedMatches().map((match) => match.doctor));
  slotsForDoctor(id: number): Slot[] {
    return this.rankedMatches().find((match) => match.doctor.id === id)?.slots ?? [];
  }

  constructor() {
    effect(() => {
      if (this.bookingResult()) this.goTo('confirmed');
    });
  }

  async analyze(): Promise<void> {
    const description = this.description().trim();
    if (!this.canAnalyze()) return;
    const inferredDuration = extractDuration(description);
    if (!this.duration().trim() && inferredDuration) this.duration.set(inferredDuration);
    const result = analyzeIntake({
      description,
      duration: this.duration(),
      details: this.details(),
      urgency: this.urgency()!,
      intensity: this.intensity(),
    });
    this.analysis.set(result);
    this.goTo(result.urgent ? 'urgent' : 'analysis');
  }

  showDoctors(): void {
    if (this.analysis() && !this.analysis()!.urgent) this.goTo('matching');
  }

  returnToForm(): void {
    this.goTo('form', 'back');
  }
  returnToAnalysis(): void {
    this.goTo('analysis', 'back');
  }

  chooseSlot(slot: Slot): void {
    const result = this.analysis();
    if (!result || result.urgent) return;
    this.book.emit({
      slotId: slot.id,
      specialty: result.specialty,
      motif: buildAppointmentMotif(result),
    });
  }

  date(value: string): string {
    return new Date(value).toLocaleString('fr-FR', {
      weekday: 'short',
      day: 'numeric',
      month: 'short',
      hour: '2-digit',
      minute: '2-digit',
    });
  }

  restartFlow(): void {
    this.description.set('');
    this.duration.set('');
    this.details.set('');
    this.urgency.set(null);
    this.intensity.set('moderee');
    this.analysis.set(null);
    this.goTo('form', 'back');
    this.restart.emit();
  }

  private goTo(stage: IntakeStage, direction: 'forward' | 'back' = 'forward'): void {
    this.direction.set(direction);
    this.stage.set(stage);
  }
}
