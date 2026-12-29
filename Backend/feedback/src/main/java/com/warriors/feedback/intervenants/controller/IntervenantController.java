package com.warriors.feedback.intervenants.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.warriors.feedback.intervenants.model.Affectation;
import com.warriors.feedback.intervenants.model.Intervenant;
import com.warriors.feedback.intervenants.service.IntervenantService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Intervenants et affectations")
@RestController
public class IntervenantController {

    private final IntervenantService intervenantService;

    public IntervenantController(IntervenantService intervenantService) {
        this.intervenantService = intervenantService;
    }

    @Operation(summary = "Creer un intervenant")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Intervenant cree"),
        @ApiResponse(responseCode = "400", description = "Donnees invalides"),
        @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide"),
        @ApiResponse(responseCode = "403", description = "Role insuffisant")
    })
    @PostMapping("/speakers")
    public ResponseEntity<Intervenant> creerIntervenant(@Valid @RequestBody Intervenant intervenant) {
        return ResponseEntity.status(HttpStatus.CREATED).body(intervenantService.creerIntervenant(intervenant));
    }

    @Operation(summary = "Affecter un intervenant a un evenement")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Affectation creee"),
        @ApiResponse(responseCode = "400", description = "Donnees invalides"),
        @ApiResponse(responseCode = "404", description = "Evenement introuvable"),
        @ApiResponse(responseCode = "409", description = "Deja affecte a cet evenement"),
        @ApiResponse(responseCode = "503", description = "Service Evenements indisponible (disjoncteur)"),
        @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide"),
        @ApiResponse(responseCode = "403", description = "Role insuffisant")
    })
    @PostMapping("/assignments")
    public ResponseEntity<Affectation> affecter(@Valid @RequestBody Affectation affectation) {
        return ResponseEntity.status(HttpStatus.CREATED).body(intervenantService.affecter(affectation));
    }

    @Operation(summary = "Lister les intervenants")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Liste des intervenants"),
        @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide")
    })
    @GetMapping("/speakers")
    public List<Intervenant> getAllIntervenants() {
        return intervenantService.getAllIntervenants();
    }

    @Operation(summary = "Lire un intervenant")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Intervenant"),
        @ApiResponse(responseCode = "404", description = "Intervenant introuvable"),
        @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide")
    })
    @GetMapping("/speakers/{id}")
    public Intervenant getIntervenant(@PathVariable("id") Long id) {
        return intervenantService.getIntervenant(id);
    }

    @Operation(summary = "Modifier un intervenant")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Intervenant modifie"),
        @ApiResponse(responseCode = "400", description = "Donnees invalides"),
        @ApiResponse(responseCode = "404", description = "Intervenant introuvable"),
        @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide"),
        @ApiResponse(responseCode = "403", description = "Role insuffisant")
    })
    @PutMapping("/speakers/{id}")
    public Intervenant updateIntervenant(@PathVariable("id") Long id, @Valid @RequestBody Intervenant intervenant) {
        return intervenantService.updateIntervenant(id, intervenant);
    }

    @Operation(summary = "Supprimer un intervenant")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Intervenant supprime"),
        @ApiResponse(responseCode = "404", description = "Intervenant introuvable"),
        @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide"),
        @ApiResponse(responseCode = "403", description = "Role insuffisant")
    })
    @DeleteMapping("/speakers/{id}")
    public ResponseEntity<Void> deleteIntervenant(@PathVariable("id") Long id) {
        intervenantService.deleteIntervenant(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Lister les affectations d'un intervenant")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Liste des affectations"),
        @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide")
    })
    @GetMapping("/speakers/{id}/assignments")
    public List<Affectation> getAffectations(@PathVariable("id") Long intervenantId) {
        return intervenantService.getAffectations(intervenantId);
    }

    @Operation(summary = "Supprimer une affectation")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Affectation supprimee"),
        @ApiResponse(responseCode = "404", description = "Affectation introuvable"),
        @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide"),
        @ApiResponse(responseCode = "403", description = "Role insuffisant")
    })
    @DeleteMapping("/assignments/{id}")
    public ResponseEntity<Void> deleteAffectation(@PathVariable("id") Long id) {
        intervenantService.deleteAffectation(id);
        return ResponseEntity.noContent().build();
    }
}
