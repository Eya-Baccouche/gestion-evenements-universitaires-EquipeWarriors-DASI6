package com.esprit.competitions.controller;

import com.esprit.competitions.dto.CompetitionDTO;
import com.esprit.competitions.dto.EvenementDTO;
import com.esprit.competitions.dto.InscriptionDTO;
import com.esprit.competitions.entity.Competition;
import com.esprit.competitions.entity.StatutCompetition;
import com.esprit.competitions.service.CompetitionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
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
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANISATEUR')")
    public ResponseEntity<Competition> changerStatut(
            @PathVariable Long id,
            @RequestParam StatutCompetition nouveauStatut) {
        return ResponseEntity.ok(competitionService.changerStatut(id, nouveauStatut));
    }

    @PutMapping("/{id}/cloturer")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANISATEUR')")
    public ResponseEntity<Competition> cloturerCompetition(@PathVariable Long id) {
        return ResponseEntity.ok(competitionService.cloturerCompetition(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANISATEUR')")
    public ResponseEntity<Competition> createCompetition(@Valid @RequestBody CompetitionDTO dto) {
        // Vérification synchrone via OpenFeign + Eureka que l'événement parent existe
        competitionService.getEvenementById(dto.getEvenementId());
        return new ResponseEntity<>(competitionService.createCompetition(dto), HttpStatus.CREATED);
    }

    @GetMapping("/evenements")
    public ResponseEntity<List<EvenementDTO>> getAllEvenements() {
        return ResponseEntity.ok(competitionService.getAllEvenements());
    }

    @GetMapping("/evenements/{id}")
    public ResponseEntity<EvenementDTO> getEvenementById(@PathVariable("id") Long id) {
        return ResponseEntity.ok(competitionService.getEvenementById(id));
    }

    @GetMapping("/{id}/evenement")
    public ResponseEntity<EvenementDTO> getEvenementOfCompetition(@PathVariable("id") Long id) {
        return ResponseEntity.ok(competitionService.getEvenementOfCompetition(id));
    }

    @GetMapping("/{id}/inscriptions/{etudiantId}")
    public ResponseEntity<InscriptionDTO> verifierInscriptionEtudiant(
            @PathVariable("id") Long competitionId,
            @PathVariable("etudiantId") Long etudiantId) {
        return ResponseEntity.ok(competitionService.verifierInscriptionEtudiant(competitionId, etudiantId));
    }
}
