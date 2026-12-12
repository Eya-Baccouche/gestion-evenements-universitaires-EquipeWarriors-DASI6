package com.warriors.planning.feign;

import com.warriors.planning.dto.EvenementDTO;
import org.springframework.stereotype.Component;

/**
 * Fallback : si le microservice Événements est indisponible,
 * on retourne null pour ne pas bloquer la réservation.
 */
@Component
public class EvenementClientFallback implements EvenementClient {

    @Override
    public EvenementDTO getEvenement(Long id) {
        return null;
    }
}
