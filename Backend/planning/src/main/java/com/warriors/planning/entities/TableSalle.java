package com.warriors.planning.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Table individuelle a l'interieur d'une salle (reservable separement). */
@Entity
@Table(name = "table_salle")
@Getter
@Setter
@NoArgsConstructor
public class TableSalle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20)
    private String numero;

    @Column(nullable = false)
    private Integer capacite;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "salle_id", nullable = false)
    private Salle salle;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutSalle statut = StatutSalle.DISPONIBLE;

    @Column(columnDefinition = "TEXT")
    private String description;
}
