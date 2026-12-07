package com.esprit.competitions.repository;

import com.esprit.competitions.entity.Competition;
import com.esprit.competitions.entity.StatutCompetition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CompetitionRepository extends JpaRepository<Competition, Long> {
    List<Competition> findByEvenementId(Long evenementId);
    boolean existsByEvenementId(Long evenementId);
    List<Competition> findByStatut(StatutCompetition statut);
}
