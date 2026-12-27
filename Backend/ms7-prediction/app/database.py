"""Acces MongoDB : chaque message recu est stocke tel quel (EvenementRecu)."""
from datetime import datetime

from pymongo import ASCENDING, MongoClient
from pymongo.errors import BulkWriteError, DuplicateKeyError

from app import config

client = MongoClient(config.MONGO_URL)
db = client[config.MONGO_DB]
evenements = db["evenements_recus"]

# eventId unique : un message recu deux fois n'est enregistre qu'une fois (idempotence)
evenements.create_index([("eventId", ASCENDING)], unique=True, sparse=True)
evenements.create_index([("type", ASCENDING), ("date", ASCENDING)])


def _document(type_evenement: str, queue: str, payload: dict, source: str) -> dict:
    return {
        "eventId": payload.get("eventId"),
        "type": type_evenement,
        "queue": queue,
        "date": lire_date(payload.get("date")),
        "payload": payload,
        "source": source,
        "recuLe": datetime.now(),
    }


def enregistrer(type_evenement: str, queue: str, payload: dict, source: str = "rabbitmq") -> bool:
    """Enregistre un evenement. Retourne False s'il etait deja connu (meme eventId)."""
    try:
        evenements.insert_one(_document(type_evenement, queue, payload, source))
        return True
    except DuplicateKeyError:
        return False


def enregistrer_plusieurs(liste: list[tuple[str, dict]], source: str = "demo") -> int:
    """Insertion en masse (historique synthetique). liste = [(type, payload), ...]"""
    if not liste:
        return 0
    try:
        resultat = evenements.insert_many([_document(t, "demo", p, source) for t, p in liste], ordered=False)
        return len(resultat.inserted_ids)
    except BulkWriteError as e:
        return e.details.get("nInserted", 0)


def lister(*types: str) -> list[dict]:
    """Tous les evenements des types demandes : [{type, date, payload}, ...]"""
    return list(evenements.find({"type": {"$in": list(types)}}, {"_id": 0, "type": 1, "date": 1, "payload": 1}))


def supprimer_demo() -> int:
    return evenements.delete_many({"source": "demo"}).deleted_count


def lire_date(valeur) -> datetime:
    try:
        return datetime.fromisoformat(str(valeur))
    except (TypeError, ValueError):
        return datetime.now()
