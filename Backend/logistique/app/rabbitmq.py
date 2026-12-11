import json
import logging
import threading
import time
from collections.abc import Callable
from datetime import datetime
import pika

from app.config import settings

logger = logging.getLogger("logistique.rabbitmq")

ROUTING_MATERIEL_RESTITUE = "materiel.restitue"
ROUTING_CONVENTION_VALIDEE = "convention.validee"
ROUTING_EVENEMENT_CREE = "evenement.cree"
ROUTING_EVENEMENT_ANNULE = "evenement.annule"

QUEUE_CONVENTION_VALIDEE = "logistique.convention.validee.queue"
QUEUE_EVENEMENT_CREE = "logistique.evenement.cree.queue"
QUEUE_EVENEMENT_ANNULE = "logistique.evenement.annule.queue"


def _connection_params() -> pika.ConnectionParameters:
    credentials = pika.PlainCredentials(settings.rabbitmq_user, settings.rabbitmq_pass)
    return pika.ConnectionParameters(
        host=settings.rabbitmq_host,
        port=settings.rabbitmq_port,
        credentials=credentials,
        heartbeat=60,
        blocked_connection_timeout=10,
        connection_attempts=2,
        retry_delay=2,
    )


class RabbitMQManager:
    def __init__(self) -> None:
        self._stop_event = threading.Event()
        self._consumer_thread: threading.Thread | None = None
        self._handlers: dict[str, Callable[[dict], None]] = {}

    def publish_materiel_restitue(
        self,
        evenement_id: int,
        equipement_id: int,
        etat: str,
        date_restitution: datetime,
    ) -> bool:
        """
        Publie l'événement `materiel.restitue` sur le TopicExchange `evenements.topic`.
        Payload compatible simultanément avec :
          - evenements-service (MaterielRestitueEvent : evenementId, etat, dateRestitution)
          - sponsors (MaterielRestitueMessage : evenementId, equipementId)
        """
        if not settings.rabbitmq_enabled:
            return False

        payload = {
            "evenementId": evenement_id,
            "equipementId": equipement_id,
            "etat": etat,
            "dateRestitution": date_restitution.isoformat(timespec="seconds"),
        }
        try:
            connection = pika.BlockingConnection(_connection_params())
            try:
                channel = connection.channel()
                channel.exchange_declare(
                    exchange=settings.rabbitmq_exchange,
                    exchange_type="topic",
                    durable=True,
                )
                channel.basic_publish(
                    exchange=settings.rabbitmq_exchange,
                    routing_key=ROUTING_MATERIEL_RESTITUE,
                    body=json.dumps(payload).encode("utf-8"),
                    properties=pika.BasicProperties(
                        content_type="application/json",
                        delivery_mode=2,
                    ),
                )
                logger.info(
                    "Événement RabbitMQ publié [%s -> %s] : %s",
                    settings.rabbitmq_exchange,
                    ROUTING_MATERIEL_RESTITUE,
                    payload,
                )
                return True
            finally:
                connection.close()
        except Exception as exc:
            logger.error("Échec publication RabbitMQ materiel.restitue : %s", exc)
            return False

    def start_consumers(self, handlers: dict[str, Callable[[dict], None]]) -> None:
        if not settings.rabbitmq_enabled:
            logger.info("Consommateurs RabbitMQ désactivés (RABBITMQ_ENABLED=false)")
            return
        self._handlers = handlers
        self._stop_event.clear()
        self._consumer_thread = threading.Thread(
            target=self._consume_loop,
            name="logistique-rabbitmq-consumer",
            daemon=True,
        )
        self._consumer_thread.start()

    def stop_consumers(self) -> None:
        self._stop_event.set()
        if self._consumer_thread and self._consumer_thread.is_alive():
            self._consumer_thread.join(timeout=3)

    def _consume_loop(self) -> None:
        bindings = [
            (QUEUE_CONVENTION_VALIDEE, ROUTING_CONVENTION_VALIDEE),
            (QUEUE_EVENEMENT_CREE, ROUTING_EVENEMENT_CREE),
            (QUEUE_EVENEMENT_ANNULE, ROUTING_EVENEMENT_ANNULE),
        ]
        while not self._stop_event.is_set():
            connection = None
            try:
                connection = pika.BlockingConnection(_connection_params())
                channel = connection.channel()
                channel.exchange_declare(
                    exchange=settings.rabbitmq_exchange,
                    exchange_type="topic",
                    durable=True,
                )
                for queue_name, routing_key in bindings:
                    channel.queue_declare(queue=queue_name, durable=True)
                    channel.queue_bind(
                        exchange=settings.rabbitmq_exchange,
                        queue=queue_name,
                        routing_key=routing_key,
                    )

                    def make_callback(rk: str):
                        def _on_message(ch, method, properties, body):
                            try:
                                data = json.loads(body.decode("utf-8"))
                                handler = self._handlers.get(rk)
                                if handler:
                                    handler(data)
                                ch.basic_ack(delivery_tag=method.delivery_tag)
                            except Exception as exc:
                                logger.error("Erreur traitement message [%s] : %s", rk, exc)
                                ch.basic_nack(delivery_tag=method.delivery_tag, requeue=False)

                        return _on_message

                    channel.basic_consume(
                        queue=queue_name,
                        on_message_callback=make_callback(routing_key),
                        auto_ack=False,
                    )

                logger.info(
                    "Consommateurs RabbitMQ actifs sur %s (%s)",
                    settings.rabbitmq_exchange,
                    ", ".join(rk for _, rk in bindings),
                )
                while not self._stop_event.is_set():
                    connection.process_data_events(time_limit=1)
            except Exception as exc:
                if not self._stop_event.is_set():
                    logger.warning("Connexion RabbitMQ interrompue (%s), reconnexion dans 5s...", exc)
                    self._stop_event.wait(5)
            finally:
                if connection and connection.is_open:
                    try:
                        connection.close()
                    except Exception:
                        pass


rabbitmq_manager = RabbitMQManager()
