import { Component, HostListener, OnInit, computed, inject, signal } from '@angular/core';
import { NgTemplateOutlet } from '@angular/common';
import {
  FormControl,
  FormGroup,
  FormsModule,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { NavigationEnd, Router, RouterOutlet } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { OAuthService } from 'angular-oauth2-oidc';
import { authConfig } from '../../core/auth/auth.config';
import { AgendaStore, Appointment, dayKey, Status } from '../../core/state/agenda.store';
import { Icon } from '../../shared/ui/icon';
import { IntakeBookingRequest, IntakeComponent } from '../../features/patient/orientation/intake.component';
import { incomingRoom, TeleconsultationComponent } from '../../shared/teleconsultation/teleconsultation.component';
import { NotificationStore, notificationTitle } from '../../core/state/notification.store';
import { ManagementComponent, ManagementKind } from '../../shared/management/management.component';
import { DemoDataService } from '../../core/data/demo-data.service';
import { View, paths } from '../../core/routing/app.routes';
import { EmailComposerComponent } from '../../shared/notifications/email-composer.component';
import { EmailDraftService } from '../../core/services/email-draft.service';
import { DialogFocusDirective } from '../../shared/ui/dialog-focus.directive';
import { UserRole } from '../../core/auth/auth.service';

type Modal = 'booking' | 'slot' | 'appointment' | 'edit' | null;
type NavItem = { id: View; label: string; icon: string };

const roleViews: Partial<Record<UserRole, View[]>> = {
  PATIENT: ['overview', 'intake', 'teleconsultation', 'appointments', 'doctors', 'payments', 'notifications'],
  MEDECIN: ['overview', 'teleconsultation', 'slots', 'appointments', 'patients', 'notifications'],
  ADMIN: ['overview', 'doctors', 'patients', 'specialties', 'appointments', 'payments', 'notifications'],
};

const rolePaths: Partial<Record<UserRole, { prefix: string; views: Partial<Record<View, string>> }>> = {
  PATIENT: { prefix: 'patient', views: {
    overview: 'dashboard', intake: 'orientation', teleconsultation: 'teleconsultation',
    appointments: 'mes-rendez-vous', doctors: 'recherche-medecins', payments: 'paiements', notifications: 'notifications',
  } },
  MEDECIN: { prefix: 'medecin', views: {
    overview: 'dashboard', teleconsultation: 'teleconsultation', slots: 'agenda-creneaux',
    appointments: 'consultations-rdv', patients: 'dossiers-patients', notifications: 'notifications',
  } },
  ADMIN: { prefix: 'admin', views: {
    overview: 'dashboard', doctors: 'gestion-medecins', patients: 'gestion-patients',
    specialties: 'specialites', appointments: 'suivi-rendez-vous', payments: 'suivi-paiements', notifications: 'notifications',
  } },
};

@Component({
  selector: 'app-root',
  imports: [
    FormsModule,
    ReactiveFormsModule,
    RouterOutlet,
    Icon,
    NgTemplateOutlet,
    IntakeComponent,
    TeleconsultationComponent,
    ManagementComponent,
    EmailComposerComponent,
    DialogFocusDirective,
  ],
  templateUrl: './main-layout.component.html',
})
export class App implements OnInit {
  private readonly oauthService = inject(OAuthService);
  readonly store = inject(AgendaStore);
  readonly data = inject(DemoDataService);
  private readonly router = inject(Router);
  readonly notifications = inject(NotificationStore);
  private readonly emailDraft = inject(EmailDraftService);
  readonly notificationTitle = notificationTitle;
  private readonly allNav: NavItem[] = [
    { id: 'overview', label: 'Accueil', icon: 'grid' },
    { id: 'intake', label: 'Assistant symptômes', icon: 'spark' },
    { id: 'teleconsultation', label: 'Téléconsultation', icon: 'video' },
    { id: 'appointments', label: 'Rendez-vous', icon: 'calendar' },
    { id: 'slots', label: 'Créneaux', icon: 'clock' },
    { id: 'doctors', label: 'Médecins', icon: 'doctor' },
    { id: 'patients', label: 'Patients', icon: 'list' },
    { id: 'specialties', label: 'Spécialités', icon: 'layers' },
    { id: 'payments', label: 'Paiements', icon: 'clipboard' },
    { id: 'notifications', label: 'Notifications', icon: 'mail' },
  ];
  readonly view = signal<View>(
    incomingRoom() ? 'teleconsultation' : this.viewFromUrl(window.location.pathname),
  );
  readonly managementKind = computed<ManagementKind | null>(() => {
    const view = this.view();
    return view === 'patients' ||
      view === 'doctors' ||
      view === 'specialties' ||
      view === 'payments' ||
      view === 'slots'
      ? view
      : null;
  });
  readonly modal = signal<Modal>(null);
  readonly selectedDay = signal(dayKey(new Date()));
  readonly month = signal(new Date(new Date().getFullYear(), new Date().getMonth(), 1));
  readonly search = signal('');
  readonly filter = signal('ALL');
  readonly slotFilter = signal(0);
  readonly selectedAppointment = signal<number | null>(null);
  readonly toast = signal('');
  readonly menuOpen = signal(false);
  readonly bookingTele = signal(false);
  readonly bookingSpecialty = signal('');
  readonly intakeAppointment = signal<Appointment | null>(null);
  private bookingFromIntake = false;
  readonly connecting = this.store.connecting;
  readonly isAuthenticated = signal(false);
  readonly userName = signal('');
  readonly userEmail = signal('');
  readonly currentSubject = signal('');
  readonly userRole = signal<'ADMIN' | 'MEDECIN' | 'PATIENT' | 'COMPTE'>('COMPTE');
  readonly navigationRole = computed(() => this.userRole());
  readonly nav = computed(() => {
    const permittedViews = roleViews[this.navigationRole()];
    return permittedViews
      ? this.allNav.filter((item) => permittedViews.includes(item.id))
      : this.allNav;
  });
  readonly bookingRoleLabel = computed(
    () =>
      ({
        ADMIN: 'Administrateur',
        MEDECIN: 'Médecin',
        PATIENT: 'Patient',
        COMPTE: 'Compte connecté',
      })[this.userRole()],
  );
  readonly bookingOwner = computed(
    () => `${this.bookingRoleLabel()} · ${this.userName() || this.userEmail() || 'Mon compte'}`,
  );
  readonly authError = signal('');

  constructor() {
    this.router.events.pipe(takeUntilDestroyed()).subscribe((event) => {
      if (event instanceof NavigationEnd) {
        this.view.set(
          incomingRoom() ? 'teleconsultation' : this.viewFromUrl(event.urlAfterRedirects),
        );
        this.modal.set(null);
      }
    });
  }

  async ngOnInit(): Promise<void> {
    this.oauthService.configure(authConfig);
    try {
      await this.oauthService.loadDiscoveryDocumentAndTryLogin();
      this.syncAuthState();
      if (new URLSearchParams(window.location.search).get('state') === 'reauth') {
        window.history.replaceState({}, document.title, window.location.pathname);
        await this.login();
        return;
      }
      if (!this.isAuthenticated()) {
        await this.login();
        return;
      }
      if (this.isAuthenticated() && this.store.mode() !== 'live') {
        await this.connectBackend();
      }
    } catch {
      this.syncAuthState();
      this.authError.set(
        'Le service de connexion est momentanément indisponible. Vérifie qu’il est démarré, puis réessaie.',
      );
    }
  }

  private syncAuthState(): void {
    const valid = this.oauthService.hasValidAccessToken();
    this.isAuthenticated.set(valid);
    const claims = this.currentClaims();
    this.currentSubject.set(typeof claims?.['sub'] === 'string' ? claims['sub'] : '');
    this.userName.set(
      typeof claims?.['name'] === 'string'
        ? claims['name']
        : typeof claims?.['preferred_username'] === 'string'
          ? claims['preferred_username']
          : '',
    );
    this.userEmail.set(typeof claims?.['email'] === 'string' ? claims['email'] : '');
    const realmAccess = claims?.['realm_access'] as { roles?: unknown } | undefined;
    const resources = claims?.['resource_access'] as
      Record<string, { roles?: unknown }> | undefined;
    const roleValues = [
      realmAccess?.roles,
      ...Object.values(resources ?? {}).map((resource) => resource.roles),
    ];
    const roles = roleValues
      .flatMap((value) => (Array.isArray(value) ? value : []))
      .filter((value): value is string => typeof value === 'string')
      .map((role) => role.toUpperCase().replace(/^ROLE_/, ''));
    this.userRole.set(
      (['ADMIN', 'MEDECIN', 'PATIENT'] as const).find((role) => roles.includes(role)) ?? 'COMPTE',
    );
  }

  private currentClaims(): Record<string, unknown> {
    const identity = this.oauthService.getIdentityClaims() as Record<string, unknown> | null;
    try {
      const payload = this.oauthService.getAccessToken().split('.')[1];
      const normalized = payload.replace(/-/g, '+').replace(/_/g, '/');
      const decoded = JSON.parse(
        atob(normalized.padEnd(Math.ceil(normalized.length / 4) * 4, '=')),
      ) as Record<string, unknown>;
      return { ...decoded, ...(identity ?? {}) };
    } catch {
      return identity ?? {};
    }
  }

  async login(): Promise<void> {
    this.authError.set('');
    try {
      if (!this.oauthService.discoveryDocumentLoaded) {
        await this.oauthService.loadDiscoveryDocument();
      }
      this.oauthService.initCodeFlow();
    } catch {
      this.authError.set(
        'La connexion n’a pas pu démarrer. Vérifie que le service de connexion est démarré, puis réessaie.',
      );
    }
  }

  logout(): void {
    this.store.disconnect();
    this.oauthService.logOut(false, 'reauth');
  }

  private viewFromUrl(url: string): View {
    const path = url.split(/[?#]/)[0].replace(/^\/+|\/+$/g, '');
    const [rolePrefix, roleView] = path.split('/');
    if (rolePrefix && roleView) {
      const scoped = Object.values(rolePaths).find((entry) => entry?.prefix === rolePrefix);
      const scopedMatch = Object.entries(scoped?.views ?? {}).find(([, segment]) => segment === roleView);
      if (scopedMatch) return scopedMatch[0] as View;
    }
    return (
      (Object.entries(paths).find(([, value]) => value === path)?.[0] as View | undefined) ??
      'overview'
    );
  }
  readonly appointmentPage = signal(0);
  readonly ascending = signal(true);
  readonly editForm = new FormGroup({
    motif: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.maxLength(1000)],
    }),
    creneauId: new FormControl(0, { nonNullable: true, validators: [Validators.required] }),
  });
  readonly bookingForm = new FormGroup({
    creneauId: new FormControl(0, { nonNullable: true, validators: [Validators.min(1)] }),
    patientId: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    motif: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.maxLength(1000)],
    }),
  });
  readonly activePatients = computed(() => this.data.patients.items().filter((p) => p.actif));
  readonly bookingSlots = computed(() => {
    const slots = this.store.available();
    const specialty = this.bookingSpecialty().toLocaleLowerCase('fr');
    if (!specialty) return slots;
    const matching = slots.filter((s) =>
      this.store
        .doctors()
        .find((d) => d.id === s.medecinId)
        ?.specialite.toLocaleLowerCase('fr')
        .includes(specialty),
    );
    return matching.length ? matching : slots;
  });
  readonly upcoming = computed(() =>
    this.store
      .appointments()
      .filter((a) => a.statut !== 'ANNULE' && new Date(a.debut).getTime() > Date.now())
      .sort((a, b) => a.debut.localeCompare(b.debut)),
  );
  emailEditing: string | null = null;
  private toastTimer?: ReturnType<typeof setTimeout>;
  bookingSlot = 0;
  patientId = '';
  bookingEmail = '';
  motif = '';
  slotDoctor = 0;
  slotStart = '';
  slotEnd = '';
  cancelConfirm = false;

  readonly today = dayKey(new Date());
  readonly title = computed(() => this.allNav.find((n) => n.id === this.view())?.label ?? '');
  readonly todayAppointments = computed(() =>
    this.store
      .appointments()
      .filter((a) => a.debut.slice(0, 10) === this.today && a.statut !== 'ANNULE'),
  );
  readonly confirmed = computed(
    () =>
      this.todayAppointments().filter((a) => a.statut === 'CONFIRME' || a.statut === 'HONORE')
        .length,
  );
  readonly freeSlots = computed(() => this.store.available().length);
  readonly monthLabel = computed(() =>
    this.month().toLocaleDateString('fr-FR', { month: 'long', year: 'numeric' }),
  );
  readonly calendarDays = computed(() => {
    const month = this.month();
    const start = new Date(month.getFullYear(), month.getMonth(), 1, 12);
    const offset = (start.getDay() + 6) % 7;
    start.setDate(start.getDate() - offset);
    const count =
      Math.ceil((offset + new Date(month.getFullYear(), month.getMonth() + 1, 0).getDate()) / 7) *
      7;
    return Array.from({ length: count }, (_, i) => {
      const date = new Date(start);
      date.setDate(start.getDate() + i);
      const key = dayKey(date);
      return {
        key,
        number: date.getDate(),
        current: date.getMonth() === month.getMonth(),
        hasAppointments: this.store
          .appointments()
          .some((a) => a.debut.slice(0, 10) === key && a.statut !== 'ANNULE'),
      };
    });
  });
  readonly dayLabel = computed(() =>
    this.formatDay(this.selectedDay(), { weekday: 'long', day: 'numeric', month: 'long' }),
  );
  readonly filteredAppointments = computed(() => {
    const term = this.search().trim().toLocaleLowerCase('fr');
    return this.store
      .appointments()
      .filter(
        (a) =>
          (this.view() !== 'overview' || a.debut.slice(0, 10) === this.selectedDay()) &&
          (this.filter() === 'ALL' || a.statut === this.filter()) &&
          (!term ||
            [a.nomMedecin, a.patientId, a.motif].some((v) =>
              v.toLocaleLowerCase('fr').includes(term),
            )),
      )
      .sort((a, b) => a.debut.localeCompare(b.debut) * (this.ascending() ? 1 : -1));
  });
  readonly appointmentPages = computed(() =>
    Math.max(1, Math.ceil(this.filteredAppointments().length / 8)),
  );
  readonly currentAppointmentPage = computed(() =>
    Math.min(this.appointmentPage(), this.appointmentPages() - 1),
  );
  readonly visibleAppointments = computed(() =>
    this.view() === 'appointments'
      ? this.filteredAppointments().slice(
          this.currentAppointmentPage() * 8,
          this.currentAppointmentPage() * 8 + 8,
        )
      : this.filteredAppointments(),
  );
  readonly selectedItem = computed(() =>
    this.store.appointments().find((a) => a.id === this.selectedAppointment()),
  );
  readonly sortedSlots = computed(() =>
    this.store
      .slots()
      .filter((s) => !this.slotFilter() || s.medecinId === this.slotFilter())
      .sort((a, b) => a.debut.localeCompare(b.debut)),
  );

  navigate(view: View): void {
    this.view.set(view);
    this.search.set('');
    this.filter.set('ALL');
    this.slotFilter.set(0);
    this.menuOpen.set(false);
    this.appointmentPage.set(0);
    const scoped = rolePaths[this.navigationRole()];
    const scopedPath = scoped?.views[view];
    const target = scopedPath && scoped ? `/${scoped.prefix}/${scopedPath}` : '/' + paths[view];
    void this.router.navigateByUrl(target);
    window.scrollTo({
      top: 0,
      behavior: window.matchMedia('(prefers-reduced-motion: reduce)').matches
        ? 'instant'
        : 'smooth',
    });
  }
  showDoctorSlots(id: number): void {
    this.navigate('slots');
    this.slotFilter.set(id);
  }
  moveMonth(offset: number): void {
    const m = this.month();
    this.month.set(new Date(m.getFullYear(), m.getMonth() + offset, 1));
  }
  selectDay(key: string): void {
    this.selectedDay.set(key);
    const date = new Date(key + 'T12:00:00');
    this.month.set(new Date(date.getFullYear(), date.getMonth(), 1));
  }
  goToday(): void {
    this.selectDay(this.today);
  }
  formatDay(key: string, options: Intl.DateTimeFormatOptions): string {
    return new Date(key.slice(0, 10) + 'T12:00:00').toLocaleDateString('fr-FR', options);
  }
  time(value: string): string {
    return value.slice(11, 16).replace(':', ' h ');
  }
  initials(name: string): string {
    return name
      .replace(/^Dr\s+/i, '')
      .split(/\s+/)
      .filter(Boolean)
      .slice(0, 2)
      .map((p) => p[0].toUpperCase())
      .join('');
  }
  doctorName(id: number): string {
    return this.store.doctors().find((d) => d.id === id)?.nom ?? 'Médecin #' + id;
  }
  statusLabel(status: Status): string {
    return { RESERVE: 'En attente', CONFIRME: 'Confirmé', ANNULE: 'Annulé', HONORE: 'Terminé' }[
      status
    ];
  }
  openBooking(
    slotId = 0,
    tele = false,
    specialty = '',
    prefilledMotif = '',
    fromIntake = false,
  ): void {
    const keycloakSub = this.currentSubject();
    this.bookingTele.set(tele);
    this.bookingSpecialty.set(specialty);
    this.bookingSlot = slotId;
    this.patientId = keycloakSub;
    this.bookingEmail = this.notifications.email();
    this.motif = prefilledMotif || (tele ? 'Téléconsultation' : '');
    this.bookingFromIntake = fromIntake;
    this.bookingForm.reset({ creneauId: slotId, patientId: keycloakSub, motif: this.motif });
    this.store.error.set('');
    this.modal.set('booking');
  }
  orientedBooking(request: IntakeBookingRequest): void {
    this.intakeAppointment.set(null);
    this.openBooking(request.slotId, true, request.specialty, request.motif, true);
  }
  clearIntakeAppointment(): void {
    this.intakeAppointment.set(null);
  }
  deliveryLabel(status: string): string {
    return (
      (
        {
          ENVOYE: 'E-mail envoyé',
          EN_ATTENTE: 'E-mail en attente',
          ECHEC: 'Envoi e-mail échoué',
          APPLICATION: 'Notification dans l’application',
        } as Record<string, string>
      )[status] ?? 'Notification'
    );
  }
  openNotification(id: number): void {
    this.notifications.markKeys(
      this.notifications
        .feed()
        .filter((n) => n.appointmentId === id)
        .map((n) => n.key),
    );
    const appointment = this.store.appointments().find((a) => a.id === id);
    if (appointment) this.openAppointment(appointment);
  }
  notificationSettings(): void {
    this.close();
    this.navigate('notifications');
  }
  saveEmail(): void {
    if (this.notifications.save(this.emailEditing ?? this.notifications.email())) {
      this.emailEditing = null;
      this.notify('Adresse de notification enregistrée sur cet appareil.');
    } else this.notify('Saisissez une adresse e-mail valide.');
  }
  prepareEmailReminder(): void {
    const item = this.selectedItem();
    if (!item) return;
    const date = new Date(item.debut).toLocaleString('fr-FR', {
      dateStyle: 'long',
      timeStyle: 'short',
    });
    this.emailDraft.reminder.set({
      patientId: item.patientId,
      message:
        'Bonjour, ceci est un rappel de votre rendez-vous MediConnect prévu le ' +
        date +
        '. Merci.',
    });
    this.close();
    this.navigate('notifications');
  }
  addLocalReminder(): void {
    const item = this.selectedItem();
    if (!item) return;
    this.data.notify(item.id, 'RAPPEL');
    this.notify('Rappel local ajouté sur cet appareil. Aucun e-mail envoyé.');
  }
  openSlot(): void {
    this.slotDoctor = this.store.doctors()[0]?.id ?? 0;
    this.slotStart = '';
    this.slotEnd = '';
    this.store.error.set('');
    this.modal.set('slot');
  }
  openAppointment(item: Appointment): void {
    this.selectedAppointment.set(item.id);
    this.cancelConfirm = false;
    this.store.error.set('');
    this.modal.set('appointment');
  }
  editAppointment(): void {
    const item = this.selectedItem();
    if (!item) return;
    this.editForm.reset({ motif: item.motif, creneauId: item.creneauId });
    this.store.error.set('');
    this.modal.set('edit');
  }
  async saveAppointment(): Promise<void> {
    if (this.editForm.invalid) {
      this.editForm.markAllAsTouched();
      return;
    }
    const id = this.selectedAppointment();
    const value = this.editForm.getRawValue();
    if (
      id !== null &&
      (await this.store.updateAppointment(id, value.motif, Number(value.creneauId)))
    ) {
      this.modal.set('appointment');
      this.notify('Rendez-vous modifié dans MS3.');
    }
  }
  close(): void {
    if (!this.store.busy()) {
      this.modal.set(null);
      this.store.error.set('');
    }
  }
  @HostListener('document:keydown.escape')
  onEscape(): void {
    if (this.modal()) this.close();
    else this.menuOpen.set(false);
  }
  notify(message: string): void {
    this.toast.set(message);
    clearTimeout(this.toastTimer);
    this.toastTimer = setTimeout(() => this.toast.set(''), 3500);
  }
  async reserve(): Promise<void> {
    if (this.bookingForm.invalid) {
      this.bookingForm.markAllAsTouched();
      return;
    }
    const value = this.bookingForm.getRawValue();
    const identity = this.currentSubject();
    if (!identity || !value.motif.trim()) {
      this.store.error.set('Reconnectez-vous avec Keycloak avant de réserver pour vous-même.');
      return;
    }
    if (
      await this.store.reserve(
        Number(value.creneauId),
        identity,
        value.motif.trim(),
        this.bookingTele(),
      )
    ) {
      const fromIntake = this.bookingFromIntake;
      this.bookingFromIntake = false;
      if (fromIntake) {
        const saved = [...this.store.appointments()]
          .reverse()
          .find((item) => item.creneauId === Number(value.creneauId));
        this.intakeAppointment.set(saved ?? null);
      }
      this.modal.set(null);
      this.notify('Rendez-vous réservé.');
      if (this.bookingTele() && !fromIntake) this.navigate('teleconsultation');
    }
  }
  async createSlot(): Promise<void> {
    if (await this.store.createSlot(Number(this.slotDoctor), this.slotStart, this.slotEnd)) {
      this.modal.set(null);
      this.notify('Créneau ajouté.');
    }
  }
  async change(action: 'confirm' | 'cancel' | 'complete'): Promise<void> {
    const id = this.selectedAppointment();
    if (id === null) return;
    if (action === 'cancel' && !this.cancelConfirm) {
      this.cancelConfirm = true;
      return;
    }
    if (await this.store.changeAppointment(id, action)) {
      this.modal.set(null);
      this.notify(
        action === 'confirm'
          ? 'Rendez-vous confirmé.'
          : action === 'cancel'
            ? 'Rendez-vous annulé.'
            : 'Consultation terminée.',
      );
    }
  }
  async connectBackend(): Promise<void> {
    try {
      await this.store.connect();
      this.notify('Connexion MS3 établie. Médecins, créneaux et rendez-vous chargés.');
    } catch {
      this.notify(this.store.error());
    }
  }
}
