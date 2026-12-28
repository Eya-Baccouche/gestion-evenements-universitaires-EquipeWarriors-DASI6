package com.esprit.competitions.controller;

import com.esprit.competitions.dto.EvaluationDTO;
import com.esprit.competitions.entity.Evaluation;
import com.esprit.competitions.service.EvaluationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/competitions/evaluations")
@RequiredArgsConstructor
public class EvaluationController {

    private final EvaluationService evaluationService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANISATEUR', 'JURY')")
    public ResponseEntity<Evaluation> evaluerProjet(@Valid @RequestBody EvaluationDTO dto) {
        return new ResponseEntity<>(evaluationService.evaluerProjet(dto), HttpStatus.CREATED);
    }
}
