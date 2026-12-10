package com.warriors.planning.controllers;

import com.warriors.planning.config.AccessControl;
import com.warriors.planning.dto.TableSalleDTO;
import com.warriors.planning.services.TableSalleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Tables d'une salle : lecture pour tous, ecriture ADMIN. */
@RestController
@RequestMapping("/api/planning/tables")
@RequiredArgsConstructor
public class TableSalleController {

    private final TableSalleService service;

    @GetMapping
    public List<TableSalleDTO> list(@RequestParam(required = false) Long salleId) {
        return service.findAll(salleId);
    }

    @GetMapping("/{id}")
    public TableSalleDTO get(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    public ResponseEntity<TableSalleDTO> create(@Valid @RequestBody TableSalleDTO dto, @RequestHeader(value = AccessControl.HEADER_ROLE, required = false) String role) {
        AccessControl.exigerAdmin(role);
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(dto));
    }

    @PutMapping("/{id}")
    public TableSalleDTO update(@PathVariable Long id, @Valid @RequestBody TableSalleDTO dto, @RequestHeader(value = AccessControl.HEADER_ROLE, required = false) String role) {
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
