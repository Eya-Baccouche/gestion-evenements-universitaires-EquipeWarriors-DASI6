package com.universite.evenements.client;

import com.universite.evenements.dto.PlanningDisponibiliteResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDateTime;

@FeignClient(name = "planning-service")
public interface PlanningClient {

    @GetMapping("/api/salles/{id}/disponibilite")
    PlanningDisponibiliteResponse verifierDisponibilite(
            @PathVariable("id") Long id,
            @RequestParam("debut") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime debut,
            @RequestParam("fin") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fin,
            @RequestParam(value = "evenementId", required = false) Long evenementId
    );
}
