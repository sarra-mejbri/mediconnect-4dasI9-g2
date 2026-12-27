# Instructions pour GitHub Copilot — Front MediConnect

Projet Angular 21 du mini-projet AWD (4DASI9, groupe 2). Respecter le format du cours Angular :

- Composants **standalone** (`imports: [...]` dans `@Component`), fichiers `nom.ts / nom.html / nom.css`, sans suffixe `.component`.
- État avec **`signal` / `computed`**, injection avec **`inject()`** (pas de constructeur), `input()` pour les entrées.
- Templates avec **`@if` / `@for (...; track ...)` / `@switch`** — jamais `*ngIf` / `*ngFor`, jamais de `NgModule`.
- Formulaires : `FormsModule` + `[(ngModel)]` (sur un signal ou un objet simple), attribut `name` obligatoire dans un `<form>`.
- Style : **Bootstrap 5** + **Bootstrap Icons** (importés dans `src/styles.css`). Réutiliser les classes du thème : `mc-card`, `mc-card-lien`, `mc-icone`, `mc-pastille`, `btn-mc`, `mc-avatar`, `mc-vide`.
- Langage simple pour le grand public : jamais d'identifiants techniques (P001, M001, #12, noms de microservices) à l'écran. Utiliser `AnnuaireService` (noms des patients/médecins) et les noms renvoyés par MS1 (médicaments, pharmacies).
- Mise en page : `layout/shell` (menu latéral pour l'ADMIN, fond illustré + cartes animées pour les autres rôles). Chaque page commence par `<app-page-title>`.
- Dossiers : `models/` (classes), `services/` (HttpClient), `pages/`, `components/`, `layout/`, `guards/`.

## Règles d'architecture
- Tous les appels passent par l'**API Gateway** avec des URL relatives `/api/...` (proxy `proxy.conf.json` en dev, nginx dans Docker). Ne jamais appeler un microservice directement (8081–8087).
- Authentification : `keycloak-angular` (`provideKeycloak` dans `app.config.ts`) redirige vers la page de connexion Keycloak (client public `mediconnect-frontend`, PKCE) ; `includeBearerTokenInterceptor` ajoute le `Bearer` aux appels `/api/...` ; `AuthService` lit le profil et les rôles dans le token. Rôles lus dans `resource_access.mediconnect-gateway.roles` : PATIENT, MEDECIN, PHARMACIEN, LABORANTIN, ADMIN.
- Ne pas modifier le backend (`Backend/`) ni le `docker-compose.yml` depuis ce projet.
- Ne pas inventer d'endpoints ni de champs : utiliser uniquement ceux ci-dessous (voir aussi `Documentation/Communication.md`).

## Endpoints disponibles via la Gateway
- **MS1** `/api/medications/all|get/{id}|search/{nom}`, `/api/pharmacies/all`, `/api/stocks/pharmacie/{id}`, `/api/reservations/all|patient/{id}|add/{idStock}|changer-statut/{id}/{statut}`
- **MS2** `/api/labs`, `/api/lab-requests?patientId=&statut=`, `/api/lab-requests/{id}/analyses`, `/api/analyses/{id}/result` (GET/POST)
- **MS3** `/api/doctors?specialite=&ville=`, `/api/doctors/{id}/slots`, `/api/appointments` (GET/POST), `/api/appointments/{id}/cancel|status` (PATCH)
- **MS4** `/api/treatments?patientId=`, `/api/treatments/{id}`, `/api/treatments/{id}/prescriptions`, `/api/prescriptions/{id}/intakes`, `/api/intakes/{id}` (PUT), `/api/reminders?patientId=`
- **MS5** `/api/zones`, `/api/on-call/shifts`, `/api/on-call/pharmacies?zone=&date=`, `/api/on-call/emergency-services?lat=&lng=&rayonKm=`
- **MS6** `/api/admissions?patientId=&statut=`, `/api/rooms`, `/api/rooms/available`, `/api/admissions/{id}/stays`, `/api/admissions/{id}/discharge`
- **MS7** `/api/forecast/medications`, `/api/forecast/rooms?jours=`, `/api/forecast/adherence?patientId=`, `/api/recommendations/pharmacies?medicamentId=`, `/api/recommendations/restock?pharmacieId=`, `/api/demo/seed` (POST)

Les modèles TypeScript dans `src/app/models/` reprennent exactement les champs JSON renvoyés par ces endpoints.
