package com.warriors.fidelite.controller;

import com.warriors.fidelite.config.CurrentUser;
import com.warriors.fidelite.dto.AjustementRequest;
import com.warriors.fidelite.dto.ClassementDto;
import com.warriors.fidelite.model.Compte;
import com.warriors.fidelite.model.Mouvement;
import com.warriors.fidelite.service.FidelityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/loyalty")
@RequiredArgsConstructor
@Tag(name = "Compte et classement")
@SecurityRequirement(name = "bearerAuth")
public class LoyaltyController {

    private final FidelityService service;
    private final CurrentUser currentUser;

    @Operation(summary = "Mon compte : points et niveau (200)")
    @GetMapping("/me")
    public Compte monCompte(@AuthenticationPrincipal Jwt jwt) {
        return service.monCompte(currentUser.id(jwt));
    }

    @Operation(summary = "Mon historique de mouvements, du plus recent au plus ancien (200)")
    @GetMapping("/me/movements")
    public List<Mouvement> monHistorique(@AuthenticationPrincipal Jwt jwt) {
        return service.historique(currentUser.id(jwt));
    }

    @Operation(summary = "Classement des participants par points (200)")
    @GetMapping("/leaderboard")
    public List<ClassementDto> classement(@RequestParam(defaultValue = "10") int limit) {
        return service.classement(limit);
    }

    @Operation(summary = "Compte d'un participant (200 / 404) - Admin, Organisateur")
    @PreAuthorize("hasAnyRole('ADMIN','ORGANISATEUR')")
    @GetMapping("/accounts/{participantId}")
    public Compte compte(@PathVariable Long participantId) {
        return service.compte(participantId);
    }

    @Operation(summary = "Liste des comptes, tries par points decroissants (200) - Admin, Organisateur")
    @PreAuthorize("hasAnyRole('ADMIN','ORGANISATEUR')")
    @GetMapping("/accounts")
    public List<Compte> comptes(@RequestParam(defaultValue = "0") int page,
                                @RequestParam(defaultValue = "20") int size) {
        return service.comptes(page, size);
    }

    @Operation(summary = "Historique d'un participant (200 / 404) - Admin, Organisateur")
    @PreAuthorize("hasAnyRole('ADMIN','ORGANISATEUR')")
    @GetMapping("/accounts/{participantId}/movements")
    public List<Mouvement> historiqueDe(@PathVariable Long participantId) {
        service.compte(participantId); // 404 si le compte n'existe pas
        return service.historique(participantId);
    }

    @Operation(summary = "Ajustement manuel : points positifs = ajout, negatifs = retrait (200 / 400 / 404 / 409) - Admin")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/accounts/{participantId}/adjustments")
    public Compte ajuster(@PathVariable Long participantId,
                          @Valid @RequestBody AjustementRequest request,
                          @AuthenticationPrincipal Jwt jwt) {
        return service.ajuster(participantId, request.points(), request.motif(), jwt.getSubject());
    }

    @Operation(summary = "Supprimer un compte et son historique (204 / 404) - Admin")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/accounts/{participantId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long participantId) {
        service.supprimerCompte(participantId);
    }
}
