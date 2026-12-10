package com.warriors.planning.controllers;

import com.warriors.planning.config.AccessControl;
import com.warriors.planning.dto.ReservationDTO;
import com.warriors.planning.dto.SalleDTO;
import com.warriors.planning.dto.StatutDTO;
import com.warriors.planning.entities.StatutSalle;
import com.warriors.planning.entities.TypeSalle;
import com.warriors.planning.services.SalleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Salles : lecture pour tous, ecriture ADMIN (R-A2, R-A7) ; recherche R-O5 ; planning R-O6. */
@RestController
@RequestMapping("/api/planning/salles")
@RequiredArgsConstructor
public class SalleController {

    private final SalleService service;

    @GetMapping
    public List<SalleDTO> list(@RequestParam(required = false) TypeSalle type,
                               @RequestParam(required = false) StatutSalle statut,
                               @RequestParam(required = false) Long batimentId) {
        return service.findFiltrees(type, statut, batimentId);
    }

    @GetMapping("/disponibles")
    public List<SalleDTO> disponibles(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam @DateTimeFormat(pattern = "HH:mm") LocalTime heureDebut,
            @RequestParam @DateTimeFormat(pattern = "HH:mm") LocalTime heureFin,
            @RequestParam(required = false) TypeSalle type,
            @RequestParam(required = false) Integer capaciteMin,
            @RequestParam(required = false) Long batimentId,
            @RequestParam(required = false) String equipement) {
        return service.findSallesDisponibles(date, heureDebut, heureFin, type, capaciteMin, batimentId, equipement);
    }

    @GetMapping("/{id}")
    public SalleDTO get(@PathVariable Long id) {
        return service.findById(id);
    }

    @GetMapping("/{id}/planning")
    public List<ReservationDTO> planning(
            @PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateDebut,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFin) {
        return service.planning(id, dateDebut, dateFin);
    }

    @PostMapping
    public ResponseEntity<SalleDTO> create(@Valid @RequestBody SalleDTO dto, @RequestHeader(value = AccessControl.HEADER_ROLE, required = false) String role) {
        AccessControl.exigerAdmin(role);
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(dto));
    }

    @PutMapping("/{id}")
    public SalleDTO update(@PathVariable Long id, @Valid @RequestBody SalleDTO dto, @RequestHeader(value = AccessControl.HEADER_ROLE, required = false) String role) {
        AccessControl.exigerAdmin(role);
        return service.update(id, dto);
    }

    @PatchMapping("/{id}/statut")
    public SalleDTO statut(@PathVariable Long id, @Valid @RequestBody StatutDTO dto, @RequestHeader(value = AccessControl.HEADER_ROLE, required = false) String role) {
        AccessControl.exigerAdmin(role);
        return service.changerStatut(id, dto.statut());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, @RequestHeader(value = AccessControl.HEADER_ROLE, required = false) String role) {
        AccessControl.exigerAdmin(role);
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
