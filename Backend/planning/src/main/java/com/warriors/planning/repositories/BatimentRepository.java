package com.warriors.planning.repositories;

import com.warriors.planning.entities.Batiment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BatimentRepository extends JpaRepository<Batiment, Long> {

    boolean existsByNomIgnoreCase(String nom);

    boolean existsByNomIgnoreCaseAndIdNot(String nom, Long id);

    Optional<Batiment> findByNom(String nom);
}
