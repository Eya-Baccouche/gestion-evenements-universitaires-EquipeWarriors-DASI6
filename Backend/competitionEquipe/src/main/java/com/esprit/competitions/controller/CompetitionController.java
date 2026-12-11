package com.esprit.competitions.controller;

import com.esprit.competitions.dto.CompetitionDTO;
import com.esprit.competitions.dto.InscriptionDTO;
import com.esprit.competitions.entity.Competition;
import com.esprit.competitions.service.CompetitionService;
import feign.FeignException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/competitions")
@RequiredArgsConstructor
public class CompetitionController {

    private final CompetitionService competitionService;

    @GetMapping
    public ResponseEntity<List<Competition>> getAllCompetitions() {
        return ResponseEntity.ok(competitionService.getAllCompetitions());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Competition> getCompetitionById(@PathVariable Long id) {
        return ResponseEntity.ok(competitionService.getCompetitionById(id));
    }


    @PutMapping("/{id}/statut")
    public ResponseEntity<Competition> changerStatut(
            @PathVariable Long id,
            @RequestParam com.esprit.competitions.entity.StatutCompetition nouveauStatut) {
        return ResponseEntity.ok(competitionService.changerStatut(id, nouveauStatut));
    }

    @PutMapping("/{id}/cloturer")
    public ResponseEntity<?> cloturerCompetition(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(competitionService.cloturerCompetition(id));
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(ex.getMessage());
        }
    }

    @PostMapping
    public ResponseEntity<?> createCompetition(@Valid @RequestBody CompetitionDTO dto) {
        try {
            competitionService.getEvenementById(dto.getEvenementId());
        } catch (FeignException ex) {
            if (ex.status() == 404 || ex.status() == 500) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("Événement introuvable avec l'ID : " + dto.getEvenementId());
            }
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body("Impossible de contacter le microservice Événements.");
        }
        return new ResponseEntity<>(competitionService.createCompetition(dto), HttpStatus.CREATED);
    }

    @GetMapping("/evenements")
    public ResponseEntity<?> getAllEvenements() {
        try {
            return ResponseEntity.ok(competitionService.getAllEvenements());
        } catch (FeignException ex) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body("Impossible de contacter le microservice Événements.");
        }
    }

    @GetMapping("/evenements/{id}")
    public ResponseEntity<?> getEvenementById(@PathVariable("id") Long id) {
        try {
            return ResponseEntity.ok(competitionService.getEvenementById(id));
        } catch (FeignException ex) {
            if (ex.status() == 404 || ex.status() == 500) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("Événement introuvable avec l'ID : " + id);
            }
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body("Impossible de contacter le microservice Événements.");
        }
    }

    @GetMapping("/{id}/evenement")
    public ResponseEntity<?> getEvenementOfCompetition(@PathVariable("id") Long id) {
        try {
            return ResponseEntity.ok(competitionService.getEvenementOfCompetition(id));
        } catch (FeignException ex) {
            if (ex.status() == 404 || ex.status() == 500) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("Événement associé introuvable pour la compétition ID : " + id);
            }
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body("Impossible de contacter le microservice Événements.");
        }
    }

    @GetMapping("/{id}/inscriptions/{etudiantId}")
    public ResponseEntity<?> verifierInscriptionEtudiant(
            @PathVariable("id") Long competitionId,
            @PathVariable("etudiantId") Long etudiantId) {
        try {
            InscriptionDTO inscription = competitionService.verifierInscriptionEtudiant(competitionId, etudiantId);
            return ResponseEntity.ok(inscription);
        } catch (FeignException ex) {
            if (ex.status() == 404 || ex.status() == 500) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("Aucune inscription trouvée pour l'étudiant " + etudiantId + " sur l'événement associé.");
            }
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body("Impossible de contacter le microservice Événements.");
        }
    }
}
