import { Component, ElementRef, OnDestroy, computed, inject, signal, viewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Icon } from '../ui/icon';
import { TeleconsultationService } from '../../core/services/teleconsultation.service';
import { DemoDataService } from '../../core/data/demo-data.service';

const JITSI_DOMAIN = 'meet.jit.si';
const ROOM_PATTERN = /^MediConnect-[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

interface JitsiApi {
  addEventListener(event: string, listener: () => void): void;
  dispose(): void;
}
interface JitsiWindow extends Window {
  JitsiMeetExternalAPI?: new (domain: string, options: {
    roomName: string; parentNode: HTMLElement; width: string; height: string; lang: string;
  }) => JitsiApi;
}

export function incomingRoom(): string {
  const room = new URLSearchParams(window.location.search).get('consultation') ?? '';
  return ROOM_PATTERN.test(room) ? room : '';
}

let scriptPromise: Promise<void> | undefined;
function loadJitsi(): Promise<void> {
  if ((window as JitsiWindow).JitsiMeetExternalAPI) return Promise.resolve();
  if (!scriptPromise) {
    scriptPromise = new Promise<void>((resolve, reject) => {
      const script = document.createElement('script');
      script.src = 'https://' + JITSI_DOMAIN + '/external_api.js';
      const timer = window.setTimeout(() => {
        script.remove(); scriptPromise = undefined; reject(new Error('Délai de chargement vidéo dépassé.'));
      }, 20000);
      script.onload = () => { clearTimeout(timer); resolve(); };
      script.onerror = () => {
        clearTimeout(timer); script.remove(); scriptPromise = undefined;
        reject(new Error('Le service vidéo est indisponible.'));
      };
      document.head.appendChild(script);
    });
  }
  return scriptPromise;
}

@Component({
  selector: 'mc-teleconsultation',
  imports: [FormsModule, Icon],
  template: `
    <section class="feature-heading">
      <div class="feature-kicker"><mc-icon name="video"/> ESPACE VIDÉO</div>
      <h1>Téléconsultation</h1>
      <p>Préparez votre caméra et rejoignez une salle de consultation.</p>
    </section>
    <section class="panel feature-panel tele-list">
      <div class="overline">DEMONSTRATION LOCALE</div><h2>Téléconsultations</h2>
      @for (consultation of video.items(); track consultation.id) {
        <button class="feed-item" [class.unread]="selectedId() === consultation.id" (click)="selectedId.set(consultation.id)">
          <span class="metric-icon mint"><mc-icon name="video"/></span>
          <span class="row-copy"><strong>Consultation #{{ consultation.appointmentId }}</strong>
            <span>{{ doctorName(consultation.medecinId) }} · {{ consultation.statut === 'TERMINEE' ? 'Terminée' : 'En attente' }}</span>
          </span><mc-icon name="right"/>
        </button>
      } @empty { <p class="hint">Aucune téléconsultation locale. Réservez une consultation en ligne.</p> }
      @if (selectedId()) { <p class="hint" role="status">Salle d’attente locale · Aucune connexion au médecin n’est établie.</p> }
    </section>
    <div class="feature-layout">
      <section class="panel feature-panel video-panel">
        <div class="panel-heading"><div><div class="overline">SALLE VIDÉO</div><h2>Aperçu de la consultation</h2></div></div>
        <div class="video-stage" [hidden]="meeting()">
          <video #preview autoplay muted playsinline [hidden]="!cameraOn()"></video>
          @if (!cameraOn()) {
            <div class="video-placeholder"><div class="video-symbol"><mc-icon name="camera"/></div><strong>Caméra désactivée</strong><span>Activez l’aperçu si vous le souhaitez.</span></div>
          }
        </div>
        <div #meetingHost class="meeting-host" [hidden]="!meeting()"></div>
        @if (!meeting()) {
          <div class="video-actions">
            <button class="secondary" [disabled]="cameraBusy()" (click)="toggleCamera()"><mc-icon name="camera"/> {{ cameraOn() ? 'Arrêter l’aperçu' : 'Tester la caméra' }}</button>
            <button class="secondary" [disabled]="micBusy()" (click)="toggleMicrophone()"><mc-icon name="mic"/> {{ micOn() ? 'Couper le micro' : 'Tester le micro' }}</button>
            @if (!room()) { <button class="primary" (click)="createRoom()"><mc-icon name="plus"/> Préparer une salle</button> }
          </div>
        } @else {
          <button class="danger-button full" (click)="leave()">Quitter la salle</button>
        }
        @if (error()) { <p class="form-error" role="alert">{{ error() }}</p> }
      </section>
      <aside class="feature-aside">
        <div class="aside-icon"><mc-icon name="video"/></div>
        <h2>Rejoindre la salle</h2>
        <p>Le service Jitsi ouvre une salle vidéo. Partagez le lien avec le professionnel concerné.</p>
        @if (room()) {
          <label class="field-label">Lien d’invitation
            <input readonly [value]="inviteLink()" (focus)="selectLink($event)"/>
          </label>
          <button class="secondary full" (click)="copyLink()"><mc-icon name="list"/> Copier le lien</button>
          @if (copyMessage()) { <p role="status">{{ copyMessage() }}</p> }
          @if (!meeting()) {
            <label class="consent"><input type="checkbox" [(ngModel)]="consent"/> J’accepte d’ouvrir le service vidéo externe.</label>
            <button class="primary full" [disabled]="!consent || loading()" (click)="join()">{{ loading() ? 'Chargement…' : 'Rejoindre la salle' }} <mc-icon name="arrow"/></button>
          }
        } @else {
          <p class="hint">Préparez une salle pour obtenir le lien d’invitation.</p>
        }
        <div class="video-note">Démonstration sur Jitsi public. N’utilisez pas de données médicales réelles sans une solution validée par votre établissement.</div>
      </aside>
    </div>
  `,
})
export class TeleconsultationComponent implements OnDestroy {
  readonly video = inject(TeleconsultationService);
  private readonly data = inject(DemoDataService);
  readonly selectedId = signal<number | null>(null);
  readonly micOn = signal(false);
  readonly micBusy = signal(false);
  private micStream?: MediaStream;
  private micAttempt = 0;
  doctorName(id: number): string { return this.data.medecins.find(id)?.nom ?? 'Médecin'; }
  private readonly preview = viewChild<ElementRef<HTMLVideoElement>>('preview');
  private readonly host = viewChild.required<ElementRef<HTMLElement>>('meetingHost');
  private stream?: MediaStream;
  private api?: JitsiApi;
  private destroyed = false;
  private cameraAttempt = 0;
  readonly room = signal(incomingRoom());
  readonly cameraOn = signal(false);
  readonly cameraBusy = signal(false);
  readonly meeting = signal(false);
  readonly loading = signal(false);
  readonly error = signal('');
  readonly copyMessage = signal('');
  consent = false;
  readonly inviteLink = computed(() => {
    const url = new URL(window.location.pathname, window.location.origin);
    url.searchParams.set('consultation', this.room());
    return url.toString();
  });

  createRoom(): void {
    this.error.set('');
    if (!globalThis.crypto?.randomUUID) {
      this.error.set('La création de salle nécessite HTTPS ou localhost.'); return;
    }
    this.room.set('MediConnect-' + crypto.randomUUID());
  }
  selectLink(event: FocusEvent): void { (event.target as HTMLInputElement).select(); }
  async copyLink(): Promise<void> {
    try { await navigator.clipboard.writeText(this.inviteLink()); this.copyMessage.set('Lien copié.'); }
    catch { this.copyMessage.set('Sélectionnez le lien pour le copier.'); }
  }
  async toggleCamera(): Promise<void> {
    this.error.set('');
    if (this.cameraOn()) { this.stopCamera(); return; }
    if (!navigator.mediaDevices?.getUserMedia) {
      this.error.set('La caméra nécessite un navigateur compatible et HTTPS ou localhost.'); return;
    }
    const attempt = ++this.cameraAttempt;
    this.cameraBusy.set(true);
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ video: { facingMode: 'user' }, audio: false });
      if (this.destroyed || attempt !== this.cameraAttempt) { stream.getTracks().forEach(t => t.stop()); return; }
      this.stream = stream;
      const preview = this.preview()?.nativeElement;
      if (!preview) { stream.getTracks().forEach(t => t.stop()); return; }
      preview.srcObject = stream;
      this.cameraOn.set(true);
    } catch {
      if (!this.destroyed) this.error.set('Caméra indisponible ou autorisation refusée.');
    } finally { this.cameraBusy.set(false); }
  }
  private stopCamera(): void {
    this.cameraAttempt++;
    this.stream?.getTracks().forEach(track => track.stop());
    this.stream = undefined;
    const preview = this.preview()?.nativeElement;
    if (preview) preview.srcObject = null;
    this.cameraOn.set(false);
  }
  async toggleMicrophone(): Promise<void> {
    this.error.set('');
    if (this.micOn()) { this.stopMicrophone(); return; }
    if (!navigator.mediaDevices?.getUserMedia) {
      this.error.set('Le microphone nécessite HTTPS ou localhost.'); return;
    }
    const attempt = ++this.micAttempt;
    this.micBusy.set(true);
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ audio: true, video: false });
      if (this.destroyed || attempt !== this.micAttempt) { stream.getTracks().forEach(t => t.stop()); return; }
      this.micStream = stream; this.micOn.set(true);
    } catch {
      if (!this.destroyed) this.error.set('Microphone indisponible ou autorisation refusée.');
    } finally { this.micBusy.set(false); }
  }
  private stopMicrophone(): void {
    this.micAttempt++;
    this.micStream?.getTracks().forEach(t => t.stop());
    this.micStream = undefined; this.micOn.set(false);
  }
  async join(): Promise<void> {
    if (!this.consent || !this.room() || this.loading()) return;
    this.error.set('');
    this.loading.set(true);
    this.stopCamera();
    this.stopMicrophone();
    try {
      await loadJitsi();
      if (this.destroyed) return;
      const Api = (window as JitsiWindow).JitsiMeetExternalAPI;
      if (!Api) throw new Error('L’API vidéo n’a pas pu être initialisée.');
      this.meeting.set(true);
      this.api = new Api(JITSI_DOMAIN, {
        roomName: this.room(), parentNode: this.host().nativeElement, width: '100%', height: '100%', lang: 'fr',
      });
      this.api.addEventListener('readyToClose', () => this.leave());
    } catch (error) {
      this.meeting.set(false);
      this.error.set(error instanceof Error ? error.message : 'Connexion vidéo impossible.');
    } finally { this.loading.set(false); }
  }
  leave(): void {
    this.api?.dispose();
    this.api = undefined;
    this.meeting.set(false);
  }
  ngOnDestroy(): void {
    this.destroyed = true;
    this.stopCamera();
    this.stopMicrophone();
    this.leave();
  }
}
