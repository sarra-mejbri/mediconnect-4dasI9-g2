"""Securite de MS7 : meme principe que les services Spring (resource server OAuth2).

- Le jeton JWT Keycloak est verifie ici aussi (signature avec les cles publiques JWKS, expiration, emetteur).
- Les roles sont lus dans resource_access.mediconnect-gateway.roles (comme la Gateway et MS1 a MS6).
- Chaque endpoint declare les roles autorises : Depends(exiger_roles("MEDECIN", "ADMIN")).
"""
import re
from dataclasses import dataclass

import jwt
from fastapi import Depends, HTTPException
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer

from app import config

CLIENT_ID = "mediconnect-gateway"
TOUS_LES_ROLES = ("PATIENT", "MEDECIN", "PHARMACIEN", "LABORANTIN", "ADMIN")

# Bouton "Authorize" dans Swagger ; auto_error=False pour renvoyer notre propre 401
_bearer = HTTPBearer(auto_error=False, description="Jeton Keycloak (sans le mot Bearer)")

# Cles publiques de Keycloak, telechargees une fois puis gardees en cache
_jwks = jwt.PyJWKClient(config.KEYCLOAK_JWK_URI, cache_keys=True, lifespan=3600)


@dataclass
class Utilisateur:
    username: str
    roles: set

    def a_un_role(self, *roles: str) -> bool:
        return bool(self.roles.intersection(roles))

    def patient_id(self) -> str | None:
        """patient1 -> P001 (convention commune de MediConnect)"""
        m = re.fullmatch(r"patient(\d+)", self.username or "")
        return f"P{int(m.group(1)):03d}" if m else None


def lire_roles(claims: dict) -> set:
    """resource_access.mediconnect-gateway.roles -> {"PATIENT", ...}"""
    client = (claims.get("resource_access") or {}).get(CLIENT_ID) or {}
    roles = client.get("roles") or []
    return {r for r in roles if isinstance(r, str)}


def decoder(token: str) -> dict:
    try:
        cle = _jwks.get_signing_key_from_jwt(token).key
    except jwt.PyJWKClientConnectionError:
        raise HTTPException(status_code=503, detail="Keycloak est indisponible : impossible de verifier le jeton")
    except jwt.PyJWTError:
        raise HTTPException(status_code=401, detail="Jeton invalide")
    try:
        return jwt.decode(token, cle, algorithms=["RS256"], issuer=config.KEYCLOAK_ISSUER,
                          options={"verify_aud": False, "require": ["exp", "iss"]})
    except jwt.ExpiredSignatureError:
        raise HTTPException(status_code=401, detail="Jeton expire : reconnectez-vous")
    except jwt.PyJWTError:
        raise HTTPException(status_code=401, detail="Jeton invalide")


def utilisateur_connecte(credentials: HTTPAuthorizationCredentials | None = Depends(_bearer)) -> Utilisateur:
    if credentials is None or not credentials.credentials:
        raise HTTPException(status_code=401, detail="Jeton absent : connectez-vous avec Keycloak")
    claims = decoder(credentials.credentials)
    return Utilisateur(username=claims.get("preferred_username", ""), roles=lire_roles(claims))


def exiger_roles(*roles: str):
    """Equivalent de @PreAuthorize("hasAnyRole(...)") des services Spring."""
    def verifier(utilisateur: Utilisateur = Depends(utilisateur_connecte)) -> Utilisateur:
        if not utilisateur.a_un_role(*roles):
            raise HTTPException(status_code=403, detail="Votre role ne permet pas cette action")
        return utilisateur
    return verifier
