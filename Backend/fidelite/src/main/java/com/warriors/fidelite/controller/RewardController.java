package com.warriors.fidelite.controller;

import com.warriors.fidelite.config.CurrentUser;
import com.warriors.fidelite.dto.EchangeResponse;
import com.warriors.fidelite.dto.RecompenseRequest;
import com.warriors.fidelite.model.CategorieRecompense;
import com.warriors.fidelite.model.Recompense;
import com.warriors.fidelite.service.FidelityService;
import com.warriors.fidelite.service.RecompenseService;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/rewards")
@RequiredArgsConstructor
@Tag(name = "Recompenses")
@SecurityRequirement(name = "bearerAuth")
public class RewardController {

    private final RecompenseService recompenseService;
    private final FidelityService fidelityService;
    private final CurrentUser currentUser;

    @Operation(summary = "Catalogue des recompenses, filtre optionnel par categorie SWEAT, GOODIES ou CERTIFICATION (200)")
    @GetMapping
    public List<Recompense> catalogue(@RequestParam(required = false) CategorieRecompense categorie) {
        return recompenseService.lister(categorie);
    }

    @Operation(summary = "Detail d'une recompense (200 / 404)")
    @GetMapping("/{id}")
    public Recompense detail(@PathVariable Long id) {
        return recompenseService.trouver(id);
    }

    @Operation(summary = "Creer une recompense (201 / 400 / 403) - Admin")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Recompense creer(@Valid @RequestBody RecompenseRequest request) {
        return recompenseService.creer(request);
    }

    @Operation(summary = "Modifier nom, cout ou stock (200 / 404) - Admin")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public Recompense modifier(@PathVariable Long id, @Valid @RequestBody RecompenseRequest request) {
        return recompenseService.modifier(id, request);
    }

    @Operation(summary = "Supprimer une recompense (204 / 404 / 403) - Admin")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        recompenseService.supprimer(id);
    }

    @Operation(summary = "Echanger des points contre une recompense (200 / 404 / 409 si points insuffisants ou stock epuise) - Participant")
    @PreAuthorize("hasRole('PARTICIPANT')")
    @PostMapping("/{id}/redeem")
    public EchangeResponse echanger(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return fidelityService.echanger(currentUser.id(jwt), id);
    }
}
