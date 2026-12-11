import logging
import httpx
from fastapi import HTTPException, status

from app.config import settings
from app.eureka_client import eureka_client

logger = logging.getLogger("logistique.evenements_client")


def verifier_evenement_existe(evenement_id: int) -> dict | None:
    """
    Appel synchrone REST vers evenements-service (GET /api/evenements/{evenementId}).
    - Retourne les infos de l'événement si trouvé (200 OK).
    - Lève 404 Not Found si evenements-service répond explicitement 404.
    - Si evenements-service est injoignable :
        * lève 503 Service Unavailable si VALIDATE_EVENEMENT_STRICT=true,
        * journalise un avertissement et laisse continuer sinon (tests autonomes).
    """
    base_url = eureka_client.discover_service_url(
        settings.evenements_service_name,
        settings.evenements_service_url,
    )
    url = f"{base_url.rstrip('/')}/api/evenements/{evenement_id}"
    try:
        with httpx.Client(timeout=3.0) as client:
            resp = client.get(url)
            if resp.status_code == 200:
                return resp.json()
            if resp.status_code == 404:
                raise HTTPException(
                    status_code=status.HTTP_404_NOT_FOUND,
                    detail=f"Événement introuvable dans evenements-service (id={evenement_id})",
                )
            logger.warning("Réponse inattendue de evenements-service (%s) sur %s", resp.status_code, url)
    except HTTPException:
        raise
    except Exception as exc:
        logger.warning("evenements-service injoignable sur %s : %s", url, exc)
        if settings.validate_evenement_strict:
            raise HTTPException(
                status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
                detail="Le microservice evenements-service est temporairement indisponible",
            ) from exc
    return None
