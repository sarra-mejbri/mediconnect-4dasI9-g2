# MediConnect – Sécurité avec Keycloak

Keycloak gère la connexion et délivre un **token JWT** qui contient les rôles de l'utilisateur.
La **Gateway** et **chaque microservice** sont des *resource servers* : ils vérifient ce token
(format de l'atelier « Keycloak Gateway » et « Sécurité de MS avec Keycloak »).

| Élément | Valeur |
|---|---|
| Keycloak (local) | http://localhost:8180 (admin / admin) |
| Realm | `mediconnect` |
| Client | `mediconnect-gateway` (secret de dev : `mediconnect-secret`) |
| Rôles (rôles **du client**) | `PATIENT`, `MEDECIN`, `PHARMACIEN`, `LABORANTIN`, `ADMIN` |
| Issuer | `http://localhost:8180/realms/mediconnect` |

> Le port 8180 est utilisé car 8080 est pris par la Gateway MediConnect.

---

## 1. Installer le realm (une seule fois, chacun sur son PC)

1. Démarrer Keycloak (Java 21) dans le dossier `bin` de Keycloak :
   ```
   $env:JAVA_HOME="C:\chemin\vers\jdk-21"
   .\kc.bat start-dev --http-port=8180
   ```
2. http://localhost:8180 → se connecter en admin.
3. **Manage realms → Create realm → Browse** → choisir `Documentation/keycloak/mediconnect-realm.json` → **Create**.

Utilisateurs de test (mot de passe = nom d'utilisateur) :

| Utilisateur | Rôle |
|---|---|
| `patient1` | PATIENT |
| `medecin1` | MEDECIN |
| `pharmacien1` | PHARMACIEN |
| `laborantin1` | LABORANTIN |
| `admin1` | ADMIN |

---

## 2. Obtenir un token (Postman)

**POST** `http://localhost:8180/realms/mediconnect/protocol/openid-connect/token`
Body → `x-www-form-urlencoded` :

| Key | Value |
|---|---|
| `grant_type` | `password` |
| `client_id` | `mediconnect-gateway` |
| `client_secret` | `mediconnect-secret` |
| `username` | `medecin1` |
| `password` | `medecin1` |

Copier `access_token` (valable 5 minutes), puis dans la requête vers l'API :
**Authorization → Bearer Token** → coller le token.

Dans **Swagger** : bouton **Authorize** → coller le token (sans le mot `Bearer`).

Le token contient : `"resource_access": { "mediconnect-gateway": { "roles": ["MEDECIN"] } }`

---

## 3. Ce qui est déjà fait

| Partie | Comportement |
|---|---|
| **Gateway** (`Backend/gateway/.../config/SecurityConfig.java`) | Sans token → **401**. Swagger, Eureka et Actuator restent ouverts. |
| **MS4** (`Backend/ms4-traitements/.../config/SecurityConfig.java`) | `@PreAuthorize` sur chaque endpoint (ex. PATIENT crée un traitement → **403**, MEDECIN → **201**). |

---

## 4. Sécuriser son microservice (chaque membre)

Modèle à copier : **MS4**.

1. **pom.xml** : ajouter
   ```xml
   <dependency>
       <groupId>org.springframework.boot</groupId>
       <artifactId>spring-boot-starter-security</artifactId>
   </dependency>
   <dependency>
       <groupId>org.springframework.boot</groupId>
       <artifactId>spring-boot-starter-oauth2-resource-server</artifactId>
   </dependency>
   ```
2. **Configuration** (fichier du service dans `config-server/src/main/resources/config/`, ou `application.properties`) :
   ```properties
   spring.security.oauth2.resourceserver.jwt.issuer-uri=${KEYCLOAK_ISSUER_URI:http://localhost:8180/realms/mediconnect}
   ```
3. **`config/SecurityConfig.java`** : copier celui de MS4 et changer seulement le `package`.
   (`@EnableMethodSecurity`, Swagger/Actuator ouverts, lecture des rôles du client `mediconnect-gateway`.)
4. **`config/OpenApiConfig.java`** : copier celui de MS4 (bouton *Authorize* dans Swagger).
5. **`@PreAuthorize`** sur les méthodes des controllers, selon le tableau 7 du dossier technique :
   ```java
   @PreAuthorize("hasAnyRole('LABORANTIN','ADMIN')")   // ex. MS2 : saisir un resultat
   @PostMapping("/results")
   ```

### Tests à faire

| Test | Attendu |
|---|---|
| Appel sans token | **401** |
| Token d'un rôle non autorisé | **403** |
| Token du bon rôle | **200 / 201** |

---

## 5. OpenFeign : transmettre le token

Une fois un service sécurisé, ses appelants Feign doivent **transmettre le token** de l'utilisateur,
sinon ils reçoivent 401. Exemple : **MS3 → MS4** (`GET /api/treatments?patientId=`) est concerné dès maintenant.

Dans le service **appelant**, ajouter `config/FeignTokenInterceptor.java` :

```java
package com.mediconnect.monservice.config; // a remplacer par le package de votre service
import feign.RequestInterceptor;
import feign.RequestTemplate;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/** Recopie l'en-tete Authorization de la requete recue dans chaque appel Feign. */
@Component
public class FeignTokenInterceptor implements RequestInterceptor {

    @Override
    public void apply(RequestTemplate template) {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) return;
        HttpServletRequest request = attrs.getRequest();
        String authorization = request.getHeader("Authorization");
        if (authorization != null) {
            template.header("Authorization", authorization);
        }
    }
}
```

> Les consommateurs RabbitMQ ne sont pas concernés : ils ne passent pas par HTTP.