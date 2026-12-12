package com.esprit.competitions.client;

import com.esprit.competitions.dto.EvenementDTO;
import com.esprit.competitions.dto.InscriptionDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@FeignClient(name = "evenements-service")
public interface EvenementClient {

    @GetMapping("/events")
    List<EvenementDTO> findAll();

    @GetMapping("/api/evenements/{evenementId}")
    EvenementDTO findById(@PathVariable("evenementId") Long evenementId);

    @GetMapping("/api/evenements/{evenementId}/inscriptions/{etudiantId}")
    InscriptionDTO verifierInscription(
            @PathVariable("evenementId") Long evenementId,
            @PathVariable("etudiantId") Long etudiantId);
}