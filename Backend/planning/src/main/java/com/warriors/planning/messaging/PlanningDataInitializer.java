package com.warriors.planning.messaging;

import com.warriors.planning.entities.Batiment;
import com.warriors.planning.entities.Salle;
import com.warriors.planning.entities.enums.StatutSalle;
import com.warriors.planning.entities.enums.TypeSalle;
import com.warriors.planning.repositories.BatimentRepository;
import com.warriors.planning.repositories.SalleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PlanningDataInitializer implements CommandLineRunner {

    private final BatimentRepository batimentRepository;
    private final SalleRepository salleRepository;

    @Override
    public void run(String... args) {
        if (salleRepository.count() == 0) {
            Batiment batiment = batimentRepository.save(Batiment.builder()
                    .nom("Batiment A - Sciences")
                    .adresse("Campus Principal")
                    .nbEtages(4)
                    .build());

            salleRepository.save(Salle.builder()
                    .nom("Amphi A")
                    .typeSalle(TypeSalle.AMPHI)
                    .capacite(300)
                    .etage(0)
                    .batiment(batiment)
                    .equipements("projecteur, sonorisation, wifi")
                    .statut(StatutSalle.DISPONIBLE)
                    .description("Grand amphitheatre pour stands et conferences")
                    .build());
        }
    }
}
