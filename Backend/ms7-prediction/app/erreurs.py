"""Erreurs au format Problem Details (RFC 9457, application/problem+json), comme les services Spring."""
from datetime import datetime

from fastapi import FastAPI, Request
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse
from starlette.exceptions import HTTPException as StarletteHTTPException

TITRES = {400: "Requete invalide", 401: "Non authentifie", 403: "Acces refuse",
          404: "Ressource introuvable", 405: "Methode non autorisee", 409: "Regle metier non respectee",
          500: "Erreur interne", 503: "Service indisponible"}


def probleme(request: Request, status: int, detail: str, **proprietes) -> JSONResponse:
    corps = {"type": "about:blank", "title": TITRES.get(status, "Erreur"), "status": status,
             "detail": detail, "instance": request.url.path,
             "timestamp": datetime.now().isoformat(timespec="seconds"), **proprietes}
    entetes = {"WWW-Authenticate": "Bearer"} if status == 401 else None
    return JSONResponse(corps, status_code=status, media_type="application/problem+json", headers=entetes)


def installer(app: FastAPI) -> None:
    @app.exception_handler(StarletteHTTPException)
    async def http(request: Request, exc: StarletteHTTPException):
        return probleme(request, exc.status_code, str(exc.detail))

    @app.exception_handler(RequestValidationError)
    async def validation(request: Request, exc: RequestValidationError):
        champs = {".".join(str(x) for x in e["loc"][1:]) or "requete": e["msg"] for e in exc.errors()}
        return probleme(request, 400, "Un ou plusieurs parametres sont invalides", champs=champs)

    @app.exception_handler(Exception)
    async def inattendue(request: Request, exc: Exception):
        print(f"[MS7] Erreur inattendue sur {request.url.path} : {exc!r}")
        return probleme(request, 500, "Erreur inattendue dans MS7")
