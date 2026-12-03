# Intégration Keycloak

## Rôle de chaque partie

Keycloak gère la connexion et émet un jeton d'accès JWT. Le backend Spring Boot agit comme un serveur de ressources : il vérifie le jeton pour chaque requête protégée, puis contrôle les rôles associés à l'utilisateur.

## Configuration actuelle du backend

Dans `Backend/src/main/resources/application.properties`, `spring.security.oauth2.resourceserver.jwt.issuer-uri` reçoit l'adresse du realm Keycloak via la variable `KEYCLOAK_ISSUER_URI`. Elle doit correspondre exactement à l'issuer du realm, par exemple `http://localhost:8081/realms/mediconnect` si le realm s'appelle `mediconnect`.

Spring récupère les clés publiques du realm et valide la signature, l'émetteur et la période de validité des JWT. Aucun mot de passe Keycloak ni secret client ne doit être placé dans le frontend.

Dans `Backend/src/main/java/org/example/rendezvous_mediconnect/config/SecurityConfig.java`, l'API est configurée comme OAuth2 Resource Server. Le convertisseur de rôles lit `realm_access.roles`, `resource_access.*.roles` ou `roles`, puis les associe aux autorités `ROLE_PATIENT`, `ROLE_DOCTOR` et `ROLE_ADMIN`.             

## Appeler l'API avec un jeton

1. Connecter l'utilisateur au realm MediConnect dans Keycloak.
2. Récupérer le jeton d'accès JWT fourni après la connexion.
3. L'envoyer à l'API dans l'en-tête `Authorization: Bearer <jeton>`.
4. Le backend valide le JWT et autorise l'action selon le rôle et les règles du rendez-vous.

Dans Swagger, utiliser **Authorize** et coller le jeton d'accès. Swagger et les endpoints de santé restent accessibles sans jeton; les opérations métier sont protégées.

## Future application Angular

Quand `Frontend` sera développé en Angular, il utilisera le flux de connexion Keycloak côté navigateur, récupérera le jeton d'accès puis l'ajoutera aux appels HTTP vers l'API sur le port `8083`. L'URL de Keycloak et le nom du client devront alors être définis pour l'environnement Angular. Ce frontend n'est pas encore créé.
