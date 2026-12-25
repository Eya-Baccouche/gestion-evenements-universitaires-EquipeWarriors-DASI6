package com.warriors.planning.feign;

import com.warriors.planning.dto.EvenementDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Fallback OpenFeign : déclenché uniquement quand le microservice Événements
 * est INDISPONIBLE (timeout, connexion refusée, circuit ouvert).
 * Retourne null → ReservationService tolère et continue sans bloquer.
 *
 * Ne pas confondre avec une erreur 404 (événement introuvable) :
 * une 404 lève une FeignException et ne passe PAS par ce fallback.
 */
@Component
@Slf4j
public class EvenementClientFallback implements EvenementClient {

    @Override
    public EvenementDTO getEvenement(Long id) {
        log.warn("[Feign FALLBACK] Microservice Événements indisponible pour evenementId={} " +
                "→ réservation tolérée sans vérification", id);
        return null;
    }
}
