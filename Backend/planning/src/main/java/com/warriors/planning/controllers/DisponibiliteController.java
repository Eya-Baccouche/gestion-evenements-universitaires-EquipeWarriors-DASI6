package com.warriors.planning.controllers;

import com.warriors.planning.dto.DisponibiliteDTO;
import com.warriors.planning.services.DisponibiliteService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

/**
 * Endpoint consomme par le client OpenFeign du service Evenements.
 * Chemin du contrat inter-services : /api/salles/{id}/disponibilite (appel direct via Eureka).
 * Le meme endpoint est aussi disponible via la Gateway : /api/planning/salles/{id}/disponibilite.
 */
@RestController
@RequiredArgsConstructor
public class DisponibiliteController {

    private final DisponibiliteService service;

    @GetMapping({"/api/salles/{id}/disponibilite", "/api/planning/salles/{id}/disponibilite"})
    public DisponibiliteDTO disponibilite(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime debut,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fin,
            @RequestParam(required = false) Long evenementId) {
        return service.verifier(id, debut, fin, evenementId);
    }
}
