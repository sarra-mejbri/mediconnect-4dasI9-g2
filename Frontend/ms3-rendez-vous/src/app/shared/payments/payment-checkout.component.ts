import { Component, computed, inject, output, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { DemoDataService } from '../../core/data/demo-data.service';
import { PaiementService } from '../../core/services/paiement.service';
import { PaymentMethod } from '../../core/models/mediconnect.models';
import { Icon } from '../ui/icon';
import { DialogFocusDirective } from '../ui/dialog-focus.directive';

interface StripePaymentLink {
  amount: number;
  currency: string;
  url: string;
  label?: string;
}

interface ExchangeRate {
  tndPerUnit: number;
  updatedAt: string;
  nextUpdate: number;
}

@Component({
  selector: 'mc-payment-checkout',
  imports: [ReactiveFormsModule, Icon, DialogFocusDirective],
  template: `
    <div class="overlay" animate.leave="dialog-leave" (click)="closed.emit(false)">
      <section class="dialog" mcDialogFocus (dialogDismiss)="closed.emit(false)" role="dialog" aria-modal="true" aria-labelledby="checkout-title" (click)="$event.stopPropagation()">
        <button class="dialog-close icon-button" aria-label="Fermer" (click)="closed.emit(false)"><mc-icon name="close"/></button>
        <div class="overline">PAIEMENT DU RENDEZ-VOUS</div><h2 id="checkout-title">Préparer un paiement</h2>
        <p class="hint">Le paiement par carte s’effectue sur la page sécurisée Stripe. MediConnect ne confirme pas le paiement automatiquement.</p>
        <form [formGroup]="form" (ngSubmit)="save()">
          <label>Rendez-vous<select formControlName="appointmentId">
            <option [ngValue]="0">Choisir un rendez-vous</option>
            @for (a of appointments; track a.id) { <option [ngValue]="a.id">#{{ a.id }} · {{ a.nomMedecin }} · {{ a.patientId }}</option> }
          </select></label>
          <label>Moyen de paiement<select formControlName="methode">
            <option value="STRIPE">Carte en ligne · Stripe</option>
            <option value="ESPECES">Espèces au cabinet</option>
            <option value="CARTE_CABINET">Carte au cabinet</option>
          </select></label>
          @if (form.controls.methode.value === 'STRIPE') {
            @if (stripeLinks().length > 0) {
              <label>Tarif fixe configuré dans Stripe<select formControlName="stripeLinkIndex">
                <option [ngValue]="-1">Choisir un tarif</option>
                @for (link of stripeLinks(); track link.url; let index = $index) {
                  <option [ngValue]="index">{{ link.label || formatPrice(link.amount, link.currency) }}</option>
                }
              </select></label>
              <p class="hint">Le lien Stripe débite le prix fixe configuré dans Stripe.</p>
            }
            <label>Lien de paiement Stripe<input type="url" [value]="manualStripeUrl()" (input)="setManualStripeUrl($event)" placeholder="https://buy.stripe.com/…" autocomplete="off"/></label>
            <p class="hint">Collez votre lien de paiement en production. Il est conservé dans ce navigateur.</p>
            <a class="stripe-dashboard-link" href="https://dashboard.stripe.com/payment-links" target="_blank" rel="noopener noreferrer">Créer ou retrouver un lien dans Stripe</a>
            <section class="payment-converter" aria-label="Convertisseur de devises">
              <div class="overline">CONVERTISSEUR INDICATIF · DT</div>
              <div class="converter-fields">
                <label>Montant en DT<input type="number" min="0" step="0.01" [value]="converterTnd()" (input)="setConverterTnd($event)"/></label>
                <label>Convertir en<select [value]="converterCurrency()" (change)="setConverterCurrency($event)">
                  @for (currency of converterCurrencies(); track currency) { <option [value]="currency">{{ currency }}</option> }
                </select></label>
                <label>Montant en {{ converterCurrency() }}<input type="number" min="0" step="0.01" [value]="converterForeign()" (input)="setConverterForeign($event)"/></label>
              </div>
              @if (rateFor(converterCurrency()); as rate) {
                <p class="conversion-result"><strong>{{ formatPrice(converterTnd(), 'TND') }} ≈ {{ formatPrice(converterTnd() / rate.tndPerUnit, converterCurrency()) }}</strong></p>
                <p class="conversion-result"><strong>{{ formatPrice(converterForeign(), converterCurrency()) }} ≈ {{ formatPrice(converterForeign() * rate.tndPerUnit, 'TND') }}</strong></p>
                <p class="hint">1 {{ converterCurrency() }} ≈ {{ rate.tndPerUnit.toFixed(4) }} DT · mis à jour {{ rate.updatedAt }}</p>
              } @else {
                <p class="hint">{{ rateError() || 'Chargement du taux de conversion…' }}</p>
              }
              <a class="rate-attribution" href="https://www.exchangerate-api.com" target="_blank" rel="noopener noreferrer">Taux indicatifs fournis par Exchange Rate API</a>
              <p class="hint">Cette estimation ne change pas le prix fixe facturé par Stripe.</p>
            </section>
          } @else {
            <label>Montant indicatif · TND<input type="number" min="0.01" step="0.01" formControlName="montant"/></label>
            <p class="hint">Ce choix enregistre uniquement un brouillon local ; aucun débit n’est effectué.</p>
          }
          <button class="primary full" type="submit" [disabled]="form.invalid || !canSubmit()">
            {{ form.controls.methode.value === 'STRIPE' ? 'Ouvrir le lien Stripe' : 'Enregistrer le brouillon local' }}
          </button>
        </form>
      </section>
    </div>
  `,
  styles: [`
    .payment-converter { margin: 16px 0; padding: 16px; border: 1px solid #cfe0eb; border-radius: 14px; background: #f5f9fc; }
    .converter-fields { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
    .conversion-result { display: flex; align-items: baseline; gap: 10px; margin: 12px 0 4px; }
    .conversion-result strong { color: #12633f; font-size: 1.15rem; }
    .conversion-result span, .rate-attribution { color: #607d93; font-size: .82rem; }
    .stripe-dashboard-link, .rate-attribution { display: inline-block; margin: 4px 0; }
    @media (max-width: 560px) { .converter-fields { grid-template-columns: 1fr; } }
  `],
})
export class PaymentCheckoutComponent {
  private readonly data = inject(DemoDataService);
  private readonly payments = inject(PaiementService);
  readonly closed = output<boolean>();
  readonly appointments = this.data.rendezVous.items().filter(a => a.statut !== 'ANNULE');
  readonly stripeLinks = signal<StripePaymentLink[]>([]);
  readonly manualStripeUrl = signal('');
  readonly rates = signal<Record<string, ExchangeRate>>({});
  readonly rateError = signal('');
  readonly converterTnd = signal(100);
  readonly converterForeign = signal(30);
  readonly converterCurrency = signal('EUR');
  readonly converterCurrencies = computed(() => Array.from(new Set(['EUR', 'USD', ...this.stripeLinks().map(link => link.currency)])));
  readonly form = new FormGroup({
    appointmentId: new FormControl(0, { nonNullable: true, validators: [Validators.min(1)] }),
    montant: new FormControl(0, { nonNullable: true }),
    methode: new FormControl<PaymentMethod>('STRIPE', { nonNullable: true, validators: [Validators.required] }),
    stripeLinkIndex: new FormControl(-1, { nonNullable: true }),
  });

  constructor() {
    try {
      localStorage.removeItem('mediconnect.stripe.test-link');
      this.manualStripeUrl.set(localStorage.getItem('mediconnect.stripe.live-link') ?? '');
    } catch { /* Stockage navigateur facultatif. */ }
    void this.loadTndRate('EUR');
    void this.loadTndRate('USD');
    void this.loadStripeLinks();
  }

  canSubmit(): boolean {
    if (this.form.controls.methode.value !== 'STRIPE') return this.form.controls.montant.value > 0;
    if (this.isPaymentLinkUrl(this.manualStripeUrl())) return true;
    const index = this.form.controls.stripeLinkIndex.value;
    return index >= 0 && index < this.stripeLinks().length;
  }

  formatPrice(amount: number, currency: string): string {
    try { return new Intl.NumberFormat('fr-TN', { style: 'currency', currency }).format(amount); }
    catch { return `${amount.toFixed(2)} ${currency}`; }
  }

  rateFor(currency: string): ExchangeRate | undefined { return this.rates()[currency]; }

  setManualStripeUrl(event: Event): void {
    const value = (event.target as HTMLInputElement).value.trim();
    this.manualStripeUrl.set(value);
    try {
      if (value && this.isPaymentLinkUrl(value)) localStorage.setItem('mediconnect.stripe.live-link', value);
      else localStorage.removeItem('mediconnect.stripe.live-link');
    } catch { /* Le lien reste utilisable dans la fenêtre courante. */ }
  }

  setConverterTnd(event: Event): void {
    const value = Number((event.target as HTMLInputElement).value);
    this.converterTnd.set(Number.isFinite(value) && value >= 0 ? value : 0);
  }

  setConverterForeign(event: Event): void {
    const value = Number((event.target as HTMLInputElement).value);
    this.converterForeign.set(Number.isFinite(value) && value >= 0 ? value : 0);
  }

  setConverterCurrency(event: Event): void { this.converterCurrency.set((event.target as HTMLSelectElement).value); }

  save(): void {
    if (this.form.invalid || !this.canSubmit()) return;
    const value = this.form.getRawValue();
    const appointment = this.data.rendezVous.find(value.appointmentId);
    if (!appointment) return;

    if (value.methode === 'STRIPE') {
      const configuredLink = this.stripeLinks()[value.stripeLinkIndex];
      const url = this.isPaymentLinkUrl(this.manualStripeUrl()) ? this.manualStripeUrl() : configuredLink?.url;
      if (url) window.location.assign(url);
      return;
    }

    this.payments.create({ appointmentId: value.appointmentId, montant: value.montant,
      methode: value.methode, patientId: appointment.patientId, devise: 'TND', statut: 'EN_ATTENTE',
      date: new Date().toISOString().slice(0, 10), reference: 'BROUILLON-' + Date.now() });
    this.closed.emit(true);
  }

  private async loadStripeLinks(): Promise<void> {
    try {
      const response = await fetch('/stripe-payment-links.json', { cache: 'no-store' });
      if (!response.ok) return;
      const payload: unknown = await response.json();
      if (!payload || typeof payload !== 'object' || !('paymentLinks' in payload)
        || !Array.isArray(payload.paymentLinks)) return;
      const links = payload.paymentLinks.flatMap((item: unknown): StripePaymentLink[] => {
        if (!item || typeof item !== 'object') return [];
        const entry = item as Record<string, unknown>;
        const amount = Number(entry['amount']);
        const currency = typeof entry['currency'] === 'string' ? entry['currency'].toUpperCase() : '';
        const rawUrl = typeof entry['url'] === 'string' ? entry['url'] : '';
        const label = typeof entry['label'] === 'string' ? entry['label'].trim() : undefined;
        let url: URL;
        try { url = new URL(rawUrl); } catch { return []; }
        if (!Number.isFinite(amount) || amount <= 0 || !/^[A-Z]{3}$/.test(currency)
          || url.protocol !== 'https:' || url.hostname !== 'buy.stripe.com'
          || url.pathname.toLowerCase().includes('/test_')) return [];
        return [{ amount, currency, url: url.toString(), label }];
      });
      this.stripeLinks.set(links);
      await Promise.all(Array.from(new Set(links.map(link => link.currency))).map(currency => this.loadTndRate(currency)));
    } catch { /* Un lien peut aussi être collé directement dans le formulaire. */ }
  }

  private isPaymentLinkUrl(value: string): boolean {
    try {
      const url = new URL(value);
      return url.protocol === 'https:' && url.hostname === 'buy.stripe.com'
        && !url.pathname.toLowerCase().includes('/test_');
    } catch { return false; }
  }

  private async loadTndRate(currency: string): Promise<void> {
    const code = currency.toUpperCase();
    const cacheKey = `mediconnect.fx.${code}.tnd`;
    try {
      const text = localStorage.getItem(cacheKey);
      if (text) {
        const cached = JSON.parse(text) as ExchangeRate;
        if (cached.nextUpdate > Math.floor(Date.now() / 1000) && cached.tndPerUnit > 0) {
          this.rates.update(current => ({ ...current, [code]: cached }));
          return;
        }
      }
    } catch { /* Ignore une cache de taux invalide. */ }

    try {
      const response = await fetch(`https://open.er-api.com/v6/latest/${encodeURIComponent(code)}`);
      if (!response.ok) throw new Error('rate unavailable');
      const payload: unknown = await response.json();
      if (!payload || typeof payload !== 'object') throw new Error('invalid rate response');
      const body = payload as Record<string, unknown>;
      const rawRates = body['rates'];
      if (body['result'] !== 'success' || !rawRates || typeof rawRates !== 'object') throw new Error('rate unavailable');
      const tndPerUnit = Number((rawRates as Record<string, unknown>)['TND']);
      if (!Number.isFinite(tndPerUnit) || tndPerUnit <= 0) throw new Error('TND rate unavailable');
      const nextUpdate = Number(body['time_next_update_unix']);
      const rate: ExchangeRate = { tndPerUnit,
        updatedAt: typeof body['time_last_update_utc'] === 'string' ? body['time_last_update_utc'] : 'date inconnue',
        nextUpdate: Number.isFinite(nextUpdate) ? nextUpdate : Math.floor(Date.now() / 1000) + 86400 };
      this.rates.update(current => ({ ...current, [code]: rate }));
      try { localStorage.setItem(cacheKey, JSON.stringify(rate)); } catch { /* Cache facultative. */ }
    } catch {
      if (!this.rates()[code]) this.rateError.set(`Taux ${code}/TND indisponible pour le moment.`);
    }
  }
}
