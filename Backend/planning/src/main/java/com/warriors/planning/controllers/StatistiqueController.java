package com.warriors.planning.controllers;

import com.warriors.planning.config.AccessControl;
import com.warriors.planning.dto.StatistiqueDTO;
import com.warriors.planning.services.StatistiqueService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

/** R-A6 : statistiques d'occupation (ADMIN). */
@RestController
@RequestMapping("/api/planning/statistiques")
@RequiredArgsConstructor
public class StatistiqueController {

    private final StatistiqueService service;

    @GetMapping("/occupation")
    public StatistiqueDTO occupation(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateDebut,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFin,
            @RequestHeader(value = AccessControl.HEADER_ROLE, required = false) String role) {
        AccessControl.exigerAdmin(role);
        return service.getStatistiques(dateDebut, dateFin);
    }
}
