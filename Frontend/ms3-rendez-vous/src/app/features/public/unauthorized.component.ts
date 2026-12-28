import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'mc-unauthorized',
  imports: [RouterLink],
  template: `
    <main class="auth-gate">
      <section class="auth-gate-card" aria-labelledby="unauthorized-title">
        <img src="/favicon.svg" alt="" class="auth-gate-logo" />
        <div class="overline">MEDICONNECT · ACCÈS SÉCURISÉ</div>
        <h1 id="unauthorized-title">Accès non autorisé</h1>
        <p>Votre compte ne possède pas le rôle nécessaire pour ouvrir cet espace.</p>
        <a class="primary auth-gate-button" routerLink="/">Retour à MediConnect</a>
      </section>
    </main>
  `,
})
export class UnauthorizedComponent {}
