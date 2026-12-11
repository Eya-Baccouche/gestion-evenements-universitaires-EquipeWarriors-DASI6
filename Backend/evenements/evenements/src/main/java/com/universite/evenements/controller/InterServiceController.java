package com.universite.evenements.controller;

import com.universite.evenements.dto.EvenementResponse;
import com.universite.evenements.dto.EvenementStatutResponse;
import com.universite.evenements.dto.InscriptionResponse;
import com.universite.evenements.service.EvenementService;
import com.universite.evenements.service.InscriptionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/evenements")
@RequiredArgsConstructor
@Tag(name = "Inter-Services", description = "Endpoints exposés pour les autres microservices")
public class InterServiceController {

    private final EvenementService evenementService;
    private final InscriptionService inscriptionService;

    @GetMapping("/{evenementId}")
    @Operation(summary = "Récupérer un événement pour validation inter-service (Sponsors, Logistique)")
    public ResponseEntity<EvenementResponse> getEvenement(@PathVariable Long evenementId) {
        return ResponseEntity.ok(evenementService.getById(evenementId));
    }

    @GetMapping("/{evenementId}/statut")
    @Operation(summary = "Vérifier le statut d'un événement (Feedback)")
    public ResponseEntity<EvenementStatutResponse> getStatut(@PathVariable Long evenementId) {
        EvenementResponse evenement = evenementService.getById(evenementId);
        return ResponseEntity.ok(EvenementStatutResponse.builder()
                .evenementId(evenement.getId())
                .statut(evenement.getStatut())
                .build());
    }

    @GetMapping("/{evenementId}/inscriptions/{etudiantId}")
    @Operation(summary = "Vérifier l'inscription d'un étudiant à un événement (Compétitions & Équipes)")
    public ResponseEntity<InscriptionResponse> verifierInscription(
            @PathVariable Long evenementId,
            @PathVariable Long etudiantId) {
        return ResponseEntity.ok(inscriptionService.getByEvenementAndParticipant(evenementId, etudiantId));
    }
}
