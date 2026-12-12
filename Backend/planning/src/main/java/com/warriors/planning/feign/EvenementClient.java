package com.warriors.planning.feign;

import com.warriors.planning.dto.EvenementDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Client OpenFeign vers le microservice Événements.
 * Utilisé pour vérifier qu'un événement existe avant de créer une réservation.
 * Le nom "evenements-service" doit correspondre à spring.application.name du service Événements.
 */
@FeignClient(name = "evenements-service", fallback = EvenementClientFallback.class)
public interface EvenementClient {

    @GetMapping("/api/evenements/{id}")
    EvenementDTO getEvenement(@PathVariable("id") Long id);
}
