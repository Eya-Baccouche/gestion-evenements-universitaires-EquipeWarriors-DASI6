package com.warriors.planning.services;

import com.warriors.planning.dto.BatimentDTO;
import com.warriors.planning.dto.Mapper;
import com.warriors.planning.entities.Batiment;
import com.warriors.planning.exceptions.BusinessException;
import com.warriors.planning.exceptions.ResourceNotFoundException;
import com.warriors.planning.repositories.BatimentRepository;
import com.warriors.planning.repositories.SalleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** R-A1 : CRUD des batiments. */
@Service
@RequiredArgsConstructor
@Transactional
public class BatimentService {

    private final BatimentRepository batimentRepository;
    private final SalleRepository salleRepository;

    @Transactional(readOnly = true)
    public List<BatimentDTO> findAll() {
        return batimentRepository.findAll(Sort.by("nom")).stream().map(Mapper::toDTO).toList();
    }

    @Transactional(readOnly = true)
    public BatimentDTO findById(Long id) {
        return Mapper.toDTO(trouver(id));
    }

    public BatimentDTO create(BatimentDTO dto) {
        String nom = dto.nom().trim();
        if (batimentRepository.existsByNomIgnoreCase(nom)) {
            throw new BusinessException("Un bâtiment nommé '" + nom + "' existe déjà");
        }
        Batiment b = new Batiment();
        appliquer(b, dto, nom);
        return Mapper.toDTO(batimentRepository.save(b));
    }

    public BatimentDTO update(Long id, BatimentDTO dto) {
        Batiment b = trouver(id);
        String nom = dto.nom().trim();
        if (batimentRepository.existsByNomIgnoreCaseAndIdNot(nom, id)) {
            throw new BusinessException("Un bâtiment nommé '" + nom + "' existe déjà");
        }
        appliquer(b, dto, nom);
        return Mapper.toDTO(batimentRepository.save(b));
    }

    public void delete(Long id) {
        Batiment b = trouver(id);
        if (salleRepository.existsByBatimentId(id)) {
            throw new BusinessException("Impossible de supprimer le bâtiment '" + b.getNom()
                    + "' : il contient des salles");
        }
        batimentRepository.delete(b);
    }

    private void appliquer(Batiment b, BatimentDTO dto, String nom) {
        b.setNom(nom);
        b.setAdresse(dto.adresse().trim());
        b.setNbEtages(dto.nbEtages());
    }

    private Batiment trouver(Long id) {
        return batimentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Bâtiment introuvable (id=" + id + ")"));
    }
}
