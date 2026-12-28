package com.warriors.feedback.feedback.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.warriors.feedback.feedback.model.Avis;
import com.warriors.feedback.feedback.service.AvisService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Tag(name = "Avis")
@RestController
@RequestMapping("/events/{id}/feedback")
public class FeedbackController {

    private final AvisService avisService;
    private final String userIdClaim;

    public FeedbackController(AvisService avisService,
                              @Value("${feedback.security.user-id-claim:user_id}") String userIdClaim) {
        this.avisService = avisService;
        this.userIdClaim = userIdClaim;
    }

    @Operation(summary = "Deposer un avis sur un evenement")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Avis cree"),
        @ApiResponse(responseCode = "400", description = "Donnees invalides (note, jeton sans id numerique)"),
        @ApiResponse(responseCode = "409", description = "Avis deja depose par ce participant"),
        @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide"),
        @ApiResponse(responseCode = "403", description = "Role insuffisant")
    })
    @PostMapping
    public ResponseEntity<Avis> deposerAvis(@PathVariable("id") Long evenementId, @Valid @RequestBody Avis avis,
                                            @AuthenticationPrincipal Jwt jwt) {
        // Avec Keycloak, le participant est celui du jeton (pas celui du body) ; en profil dev, jwt est null.
        if (jwt != null) {
            avis.setParticipantId(participantIdDuJeton(jwt));
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(avisService.deposerAvis(evenementId, avis));
    }

    private Long participantIdDuJeton(Jwt jwt) {
        Object valeur = jwt.getClaim(userIdClaim);
        if (valeur == null) {
            valeur = jwt.getSubject();
        }
        if (valeur == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Le jeton ne contient ni '" + userIdClaim + "' ni 'sub'");
        }
        String texte = String.valueOf(valeur).trim();
        try {
            return Long.valueOf(texte);
        } catch (NumberFormatException e) {
            // Fallback deterministe identique au frontend et a fidelite pour les nouveaux inscrits (UUID Keycloak)
            long positive = (texte.hashCode() & 0x7fffffffL);
            return positive == 0L ? 1L : positive;
        }
    }

    @Operation(summary = "Lister les avis d'un evenement")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Liste des avis"),
        @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide")
    })
    @GetMapping
    public List<Avis> getAvis(@PathVariable("id") Long evenementId) {
        return avisService.getAvisForEvenement(evenementId);
    }

    @Operation(summary = "Modifier un avis")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Avis modifie"),
        @ApiResponse(responseCode = "400", description = "Donnees invalides"),
        @ApiResponse(responseCode = "404", description = "Avis introuvable"),
        @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide"),
        @ApiResponse(responseCode = "403", description = "Role insuffisant")
    })
    @PutMapping("/{avisId}")
    public Avis updateAvis(@PathVariable("avisId") Long avisId, @Valid @RequestBody Avis avis) {
        return avisService.updateAvis(avisId, avis);
    }

    @Operation(summary = "Supprimer un avis")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Avis supprime"),
        @ApiResponse(responseCode = "404", description = "Avis introuvable"),
        @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide"),
        @ApiResponse(responseCode = "403", description = "Role insuffisant")
    })
    @DeleteMapping("/{avisId}")
    public ResponseEntity<Void> deleteAvis(@PathVariable("avisId") Long avisId) {
        avisService.deleteAvis(avisId);
        return ResponseEntity.noContent().build();
    }
}
