package com.warriors.planning.controllers;

import com.warriors.planning.config.AccessControl;
import com.warriors.planning.dto.RefusDTO;
import com.warriors.planning.dto.ReservationCreateDTO;
import com.warriors.planning.dto.ReservationDTO;
import com.warriors.planning.entities.StatutReservation;
import com.warriors.planning.services.ReservationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/** Reservations : cote organisateur (R-O1 a R-O4) et cote admin (R-A3 a R-A5). */
@RestController
@RequestMapping("/api/planning/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService service;

    /** R-A5 : toutes les reservations, avec filtres facultatifs (ADMIN). */
    @GetMapping
    public List<ReservationDTO> list(
            @RequestParam(required = false) StatutReservation statut,
            @RequestParam(required = false) Long salleId,
            @RequestParam(required = false) String demandePar,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateDebut,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFin,
            @RequestHeader(value = AccessControl.HEADER_ROLE, required = false) String role) {
        AccessControl.exigerAdmin(role);
        return service.findFiltrees(statut, salleId, demandePar, dateDebut, dateFin);
    }

    /** R-O4 : mes reservations. */
    @GetMapping("/mes-reservations")
    public List<ReservationDTO> mesReservations(@RequestHeader(value = AccessControl.HEADER_USER, defaultValue = "organisateur") String user) {
        return service.findByDemandeur(user);
    }

    @GetMapping("/{id}")
    public ReservationDTO get(@PathVariable Long id) {
        return service.findById(id);
    }

    /** R-O1 : nouvelle demande (EN_ATTENTE). */
    @PostMapping
    public ResponseEntity<ReservationDTO> create(@Valid @RequestBody ReservationCreateDTO dto, @RequestHeader(value = AccessControl.HEADER_USER, defaultValue = "organisateur") String user, @RequestHeader(value = AccessControl.HEADER_ROLE, required = false) String role) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.create(dto, user, AccessControl.role(role)));
    }

    /** R-O2 : modifier sa demande EN_ATTENTE. */
    @PutMapping("/{id}")
    public ReservationDTO update(@PathVariable Long id, @Valid @RequestBody ReservationCreateDTO dto, @RequestHeader(value = AccessControl.HEADER_USER, defaultValue = "organisateur") String user) {
        return service.update(id, dto, user);
    }

    /** R-O3 / R-A4 : annuler. */
    @PatchMapping("/{id}/annuler")
    public ReservationDTO annuler(@PathVariable Long id, @RequestHeader(value = AccessControl.HEADER_USER, defaultValue = "organisateur") String user, @RequestHeader(value = AccessControl.HEADER_ROLE, required = false) String role) {
        return service.annuler(id, user, AccessControl.role(role));
    }

    /** R-A3 : valider (ADMIN). */
    @PatchMapping("/{id}/valider")
    public ReservationDTO valider(@PathVariable Long id, @RequestHeader(value = AccessControl.HEADER_ROLE, required = false) String role) {
        AccessControl.exigerAdmin(role);
        return service.valider(id);
    }

    /** R-A3 : refuser avec motif (ADMIN). */
    @PatchMapping("/{id}/refuser")
    public ReservationDTO refuser(@PathVariable Long id, @Valid @RequestBody RefusDTO dto, @RequestHeader(value = AccessControl.HEADER_ROLE, required = false) String role) {
        AccessControl.exigerAdmin(role);
        return service.refuser(id, dto.motifRefus());
    }
}
