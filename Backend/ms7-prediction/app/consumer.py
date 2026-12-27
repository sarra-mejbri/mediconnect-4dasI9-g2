"""Communication asynchrone : MS7 ecoute ses 10 queues RabbitMQ (une par evenement)."""
import json
import threading
import time

import pika

from app import config, database


def _callback(queue: str):
    def traiter(channel, method, properties, body):
        type_evenement = config.QUEUES[queue]
        try:
            payload = json.loads(body.decode("utf-8"))
            nouveau = database.enregistrer(type_evenement, queue, payload)
            print(f"[MS7] {type_evenement} recu ({queue}) : {'enregistre' if nouveau else 'deja connu'}")
        except (ValueError, UnicodeDecodeError) as e:
            print(f"[MS7] Message ignore (format invalide) sur {queue} : {e}")
        channel.basic_ack(delivery_tag=method.delivery_tag)
    return traiter


def _ecouter():
    """Boucle de consommation ; se reconnecte si RabbitMQ est arrete."""
    while True:
        try:
            connexion = pika.BlockingConnection(pika.ConnectionParameters(
                host=config.RABBITMQ_HOST, port=config.RABBITMQ_PORT,
                credentials=pika.PlainCredentials(config.RABBITMQ_USER, config.RABBITMQ_PASSWORD),
                heartbeat=60))
            channel = connexion.channel()
            for queue in config.QUEUES:
                # Queue durable : les messages sont gardes si MS7 est arrete
                channel.queue_declare(queue=queue, durable=True)
                channel.basic_consume(queue=queue, on_message_callback=_callback(queue))
            print(f"[MS7] A l'ecoute de {len(config.QUEUES)} queues RabbitMQ")
            channel.start_consuming()
        except pika.exceptions.AMQPError as e:
            print(f"[MS7] RabbitMQ indisponible ({e.__class__.__name__}), nouvel essai dans 10 s")
            time.sleep(10)


def demarrer():
    threading.Thread(target=_ecouter, name="ms7-rabbitmq", daemon=True).start()
