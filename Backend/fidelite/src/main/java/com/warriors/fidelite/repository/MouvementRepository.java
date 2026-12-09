package com.warriors.fidelite.repository;

import com.warriors.fidelite.model.Mouvement;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface MouvementRepository extends MongoRepository<Mouvement, Long> {

    List<Mouvement> findByParticipantIdOrderByDateDesc(Long participantId);

    boolean existsByCle(String cle);

    void deleteByParticipantId(Long participantId);
}
