package com.warriors.planning.controllers;

import com.warriors.planning.config.AccessControl;
import com.warriors.planning.dto.BatimentDTO;
import com.warriors.planning.services.BatimentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** R-A1 : gestion des batiments (ADMIN). */
@RestController
@RequestMapping("/api/planning/batiments")
@RequiredArgsConstructor
public class BatimentController {

    private final BatimentService service;

    @GetMapping
    public List<BatimentDTO> list() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public BatimentDTO get(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    public ResponseEntity<BatimentDTO> create(@Valid @RequestBody BatimentDTO dto, @RequestHeader(value = AccessControl.HEADER_ROLE, required = false) String role) {
        AccessControl.exigerAdmin(role);
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(dto));
    }

    @PutMapping("/{id}")
    public BatimentDTO update(@PathVariable Long id, @Valid @RequestBody BatimentDTO dto, @RequestHeader(value = AccessControl.HEADER_ROLE, required = false) String role) {
        AccessControl.exigerAdmin(role);
        return service.update(id, dto);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, @RequestHeader(value = AccessControl.HEADER_ROLE, required = false) String role) {
        AccessControl.exigerAdmin(role);
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
