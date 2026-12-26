<#-- Page de connexion MediConnect (theme Keycloak personnalise) -->
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="robots" content="noindex, nofollow">
    <title>Connexion · MediConnect</title>
    <link rel="icon" type="image/svg+xml" href="${url.resourcesPath}/img/favicon.svg">
    <link rel="stylesheet" href="${url.resourcesPath}/css/mediconnect.css">
</head>
<body>
<div class="fond">
    <div class="bulle b1"></div>
    <div class="bulle b2"></div>
    <div class="bulle b3"></div>

    <main class="cadre">
        <!-- Panneau bleu -->
        <section class="panneau">
            <div class="rond r1"></div>
            <div class="rond r2"></div>
            <div class="marque">
                <svg viewBox="0 0 24 24" aria-hidden="true"><path fill="currentColor" d="M12 21s-7.5-4.6-9.6-9.4C.9 8.1 3 4.5 6.6 4.5c2 0 3.6 1.1 4.4 2.6h2c.8-1.5 2.4-2.6 4.4-2.6 3.6 0 5.7 3.6 4.2 7.1C19.5 16.4 12 21 12 21z"/></svg>
                MediConnect
            </div>
            <div class="accroche-bloc">
                <h1>Votre santé,<br>plus simple au quotidien.</h1>
                <p>Trouvez vos médicaments, prenez rendez-vous, suivez vos traitements et vos résultats, au même endroit.</p>
                <div class="atouts">
                    <span>Médicaments</span><span>Rendez-vous</span><span>Rappels</span><span>Urgences</span>
                </div>
            </div>
            <div class="securite">
                <svg viewBox="0 0 24 24" aria-hidden="true"><path fill="currentColor" d="M12 2 4 5v6c0 5 3.4 9.4 8 11 4.6-1.6 8-6 8-11V5l-8-3zm0 10.9h6c-.5 3.9-3 7.4-6 8.6V13H6V6.3l6-2.3v8.9z"/></svg>
                Connexion sécurisée
            </div>
        </section>

        <!-- Formulaire -->
        <section class="formulaire">
            <div class="marque-mobile">MediConnect</div>
            <h2>Connexion</h2>
            <p class="sous-titre">Connectez-vous à votre espace MediConnect.</p>

            <#-- Erreur d'identifiants -->
            <#if messagesPerField.existsError('username','password')>
                <div class="alerte alerte-erreur" role="alert">${kcSanitize(messagesPerField.getFirstError('username','password'))?no_esc}</div>
            <#elseif message?has_content && message.type != 'success'>
                <div class="alerte alerte-${message.type}" role="alert">${kcSanitize(message.summary)?no_esc}</div>
            </#if>

            <form id="kc-form-login" action="${url.loginAction}" method="post" onsubmit="document.getElementById('kc-login').disabled = true; return true;">
                <label for="username">
                    <#if !realm.loginWithEmailAllowed>Nom d'utilisateur<#else>Nom d'utilisateur ou e-mail</#if>
                </label>
                <div class="champ">
                    <svg class="icone" viewBox="0 0 24 24" aria-hidden="true"><path fill="currentColor" d="M12 12a4.5 4.5 0 1 0 0-9 4.5 4.5 0 0 0 0 9zm0 2c-4 0-8 2-8 5v2h16v-2c0-3-4-5-8-5z"/></svg>
                    <input id="username" name="username" type="text" value="${(login.username!'')}" autofocus autocomplete="username"
                           aria-invalid="<#if messagesPerField.existsError('username','password')>true</#if>">
                </div>

                <div class="ligne-label">
                    <label for="password">Mot de passe</label>
                    <#if realm.resetPasswordAllowed>
                        <a href="${url.loginResetCredentialsUrl}">Mot de passe oublié ?</a>
                    </#if>
                </div>
                <div class="champ">
                    <svg class="icone" viewBox="0 0 24 24" aria-hidden="true"><path fill="currentColor" d="M17 9h-1V7a4 4 0 0 0-8 0v2H7a2 2 0 0 0-2 2v9a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2v-9a2 2 0 0 0-2-2zm-7-2a2 2 0 1 1 4 0v2h-4V7z"/></svg>
                    <input id="password" name="password" type="password" autocomplete="current-password"
                           aria-invalid="<#if messagesPerField.existsError('username','password')>true</#if>">
                    <button type="button" class="oeil" id="voir-mdp" aria-label="Afficher le mot de passe">
                        <svg viewBox="0 0 24 24" aria-hidden="true"><path fill="currentColor" d="M12 5C6.5 5 2.7 9.6 1.5 12c1.2 2.4 5 7 10.5 7s9.3-4.6 10.5-7C21.3 9.6 17.5 5 12 5zm0 11a4 4 0 1 1 0-8 4 4 0 0 1 0 8z"/></svg>
                    </button>
                </div>

                <#if realm.rememberMe>
                    <label class="souvenir">
                        <input id="rememberMe" name="rememberMe" type="checkbox" <#if login.rememberMe??>checked</#if>>
                        Se souvenir de moi
                    </label>
                </#if>

                <input type="hidden" id="id-hidden-input" name="credentialId" <#if auth.selectedCredential?has_content>value="${auth.selectedCredential}"</#if>>
                <button class="bouton" name="login" id="kc-login" type="submit">Se connecter</button>
            </form>

            <p class="demo-titre">Comptes de démonstration (mot de passe = identifiant) :</p>
            <div class="demo">
                <button type="button" data-compte="patient1">Patient</button>
                <button type="button" data-compte="medecin1">Médecin</button>
                <button type="button" data-compte="pharmacien1">Pharmacien</button>
                <button type="button" data-compte="laborantin1">Laborantin</button>
                <button type="button" data-compte="admin1">Admin</button>
            </div>
        </section>
    </main>
</div>
<script src="${url.resourcesPath}/js/mediconnect.js"></script>
</body>
</html>
