package com.warriors.planning.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "batiment")
@Getter
@Setter
@NoArgsConstructor
public class Batiment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String nom;

    @Column(nullable = false, length = 255)
    private String adresse;

    @Column(name = "nb_etages", nullable = false)
    private Integer nbEtages;

    /** Un batiment contient plusieurs salles. */
    @OneToMany(mappedBy = "batiment")
    private List<Salle> salles = new ArrayList<>();
}
