package com.warriors.feedback.feedback.controller;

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

    @GetMapping
    public List<Avis> getAvis(@PathVariable("id") Long evenementId) {
        return avisService.getAvisForEvenement(evenementId);
    }

    @PutMapping("/{avisId}")
    public Avis updateAvis(@PathVariable("avisId") Long avisId, @Valid @RequestBody Avis avis) {
        return avisService.updateAvis(avisId, avis);
    }

    @DeleteMapping("/{avisId}")
    public ResponseEntity<Void> deleteAvis(@PathVariable("avisId") Long avisId) {
        avisService.deleteAvis(avisId);
        return ResponseEntity.noContent().build();
    }
}
