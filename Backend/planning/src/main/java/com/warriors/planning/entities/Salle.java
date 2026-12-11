package com.warriors.planning.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "salle")
@Getter
@Setter
@NoArgsConstructor
public class Salle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nom;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_salle", nullable = false, length = 30)
    private TypeSalle typeSalle;

    @Column(nullable = false)
    private Integer capacite;

    @Column(nullable = false)
    private Integer etage;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "batiment_id", nullable = false)
    private Batiment batiment;

    @Column(length = 500)
    private String equipements;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutSalle statut = StatutSalle.DISPONIBLE;

    @Column(columnDefinition = "TEXT")
    private String description;
}
