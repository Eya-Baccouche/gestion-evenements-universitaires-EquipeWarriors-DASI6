package com.warriors.fidelite.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** Compteur auto-increment (MongoDB n'a pas d'ID Long auto-genere comme MySQL/PostgreSQL). */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "compteurs")
public class Compteur {

    /** Nom de la sequence : "recompenses" ou "mouvements". */
    @Id
    private String id;

    private long seq;
}
