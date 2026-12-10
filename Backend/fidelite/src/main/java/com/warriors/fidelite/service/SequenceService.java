package com.warriors.fidelite.service;

import com.warriors.fidelite.model.Compteur;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

/** Genere des identifiants Long auto-incrementes (1, 2, 3...) pour les collections MongoDB. */
@Service
@RequiredArgsConstructor
public class SequenceService {

    public static final String RECOMPENSES = "recompenses";
    public static final String MOUVEMENTS = "mouvements";

    private final MongoTemplate mongoTemplate;

    public long suivant(String nom) {
        for (int tentative = 0; ; tentative++) {
            try {
                Compteur c = mongoTemplate.findAndModify(
                        Query.query(Criteria.where("_id").is(nom)),
                        new Update().inc("seq", 1),
                        FindAndModifyOptions.options().upsert(true).returnNew(true), Compteur.class);
                return c.getSeq();
            } catch (DuplicateKeyException e) {
                // deux premiers appels simultanes : le 2e upsert echoue, on reessaie une fois
                if (tentative >= 2) throw e;
            }
        }
    }
}
