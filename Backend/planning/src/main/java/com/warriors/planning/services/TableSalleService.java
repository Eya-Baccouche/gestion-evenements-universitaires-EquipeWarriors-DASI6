package com.warriors.planning.services;

import com.warriors.planning.dto.Mapper;
import com.warriors.planning.dto.TableSalleDTO;
import com.warriors.planning.entities.Salle;
import com.warriors.planning.entities.TableSalle;
import com.warriors.planning.exceptions.BusinessException;
import com.warriors.planning.exceptions.ResourceNotFoundException;
import com.warriors.planning.repositories.ReservationSalleRepository;
import com.warriors.planning.repositories.SalleRepository;
import com.warriors.planning.repositories.TableSalleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

/** Gestion des tables individuelles d'une salle. */
@Service
@RequiredArgsConstructor
@Transactional
public class TableSalleService {

    private final TableSalleRepository tableRepository;
    private final SalleRepository salleRepository;
    private final ReservationSalleRepository reservationRepository;

    @Transactional(readOnly = true)
    public List<TableSalleDTO> findAll(Long salleId) {
        List<TableSalle> tables = salleId == null ? tableRepository.findAll() : tableRepository.findBySalleId(salleId);
        return tables.stream()
                .sorted(Comparator.comparing((TableSalle t) -> t.getSalle().getNom())
                        .thenComparing(TableSalle::getNumero))
                .map(Mapper::toDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public TableSalleDTO findById(Long id) {
        return Mapper.toDTO(trouver(id));
    }

    public TableSalleDTO create(TableSalleDTO dto) {
        Salle salle = trouverSalle(dto.salleId());
        String numero = dto.numero().trim();
        if (tableRepository.existsByNumeroIgnoreCaseAndSalleId(numero, salle.getId())) {
            throw new BusinessException("La table '" + numero + "' existe déjà dans la salle '" + salle.getNom() + "'");
        }
        TableSalle t = new TableSalle();
        appliquer(t, dto, numero, salle);
        return Mapper.toDTO(tableRepository.save(t));
    }

    public TableSalleDTO update(Long id, TableSalleDTO dto) {
        TableSalle t = trouver(id);
        Salle salle = trouverSalle(dto.salleId());
        String numero = dto.numero().trim();
        if (tableRepository.existsByNumeroIgnoreCaseAndSalleIdAndIdNot(numero, salle.getId(), id)) {
            throw new BusinessException("La table '" + numero + "' existe déjà dans la salle '" + salle.getNom() + "'");
        }
        appliquer(t, dto, numero, salle);
        return Mapper.toDTO(tableRepository.save(t));
    }

    public void delete(Long id) {
        TableSalle t = trouver(id);
        if (reservationRepository.existsByTableSalleIdAndStatutIn(id, ReservationService.ACTIFS)) {
            throw new BusinessException("Impossible de supprimer la table '" + t.getNumero()
                    + "' : elle a des réservations actives");
        }
        tableRepository.delete(t);
    }

    private void appliquer(TableSalle t, TableSalleDTO dto, String numero, Salle salle) {
        if (dto.capacite() > salle.getCapacite()) {
            throw new BusinessException("La capacité de la table (" + dto.capacite()
                    + ") dépasse celle de la salle '" + salle.getNom() + "' (" + salle.getCapacite() + ")");
        }
        t.setNumero(numero);
        t.setCapacite(dto.capacite());
        t.setSalle(salle);
        t.setDescription(dto.description());
        if (dto.statut() != null) {
            t.setStatut(dto.statut());
        }
    }

    private TableSalle trouver(Long id) {
        return tableRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Table introuvable (id=" + id + ")"));
    }

    private Salle trouverSalle(Long id) {
        return salleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Salle introuvable (id=" + id + ")"));
    }
}
