package com.esprit.competitions.config;

import com.esprit.competitions.entity.*;
import com.esprit.competitions.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Component
@Profile("!test")
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements ApplicationRunner {

    private final CompetitionRepository competitionRepository;
    private final EquipeRepository equipeRepository;
    private final MembreEquipeRepository membreEquipeRepository;
    private final ProjetRepository projetRepository;
    private final AnnonceRepository annonceRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (competitionRepository.count() > 0) {
            return;
        }

        LocalDateTime now = LocalDateTime.now().withSecond(0).withNano(0);

        Competition aiHackathon = competitionRepository.save(Competition.builder()
                .titre("ESPRIT AI & Cloud Hackathon 2026")
                .description("48h d'innovation autour des agents intelligents et des architectures cloud sur le campus ESPRIT.")
                .dateDebut(now.plusDays(7).withHour(9).withMinute(0))
                .dateFin(now.plusDays(9).withHour(18).withMinute(0))
                .tailleEquipeMin(2)
                .tailleEquipeMax(5)
                .nbEquipesMax(15)
                .coefInnovation(0.35)
                .coefTechnique(0.40)
                .coefPitch(0.25)
                .statut(StatutCompetition.INSCRIPTION_OUVERTE)
                .evenementId(1L)
                .build());

        Equipe warriors = equipeRepository.save(Equipe.builder()
                .nom("Warriors AI")
                .codeInvitation("WARR26")
                .leaderId(123L)
                .tableId(1L)
                .competition(aiHackathon)
                .build());

        membreEquipeRepository.save(MembreEquipe.builder()
                .userId(123L)
                .role(RoleEquipe.LEADER)
                .equipe(warriors)
                .build());
        membreEquipeRepository.save(MembreEquipe.builder()
                .userId(124L)
                .role(RoleEquipe.DEVELOPPEUR_FULLSTACK)
                .equipe(warriors)
                .build());

        projetRepository.save(Projet.builder()
                .titre("SmartCampus Assistant")
                .description("Assistant universitaire intelligent pour la gestion des salles, événements et parcours étudiants.")
                .depotGithub("https://github.com/esprit-warriors/smartcampus-assistant")
                .lienPresentation("https://demo.esprit.tn/smartcampus")
                .equipe(warriors)
                .build());

        Equipe cloudInnovators = equipeRepository.save(Equipe.builder()
                .nom("Cloud Innovators")
                .codeInvitation("CLD26")
                .leaderId(125L)
                .tableId(2L)
                .competition(aiHackathon)
                .build());

        membreEquipeRepository.save(MembreEquipe.builder()
                .userId(125L)
                .role(RoleEquipe.LEADER)
                .equipe(cloudInnovators)
                .build());
        membreEquipeRepository.save(MembreEquipe.builder()
                .userId(126L)
                .role(RoleEquipe.DATA_SCIENTIST)
                .equipe(cloudInnovators)
                .build());

        projetRepository.save(Projet.builder()
                .titre("GreenCampus IoT")
                .description("Supervision énergétique en temps réel des bâtiments universitaires via capteurs IoT et IA.")
                .depotGithub("https://github.com/esprit-warriors/greencampus-iot")
                .lienPresentation("https://demo.esprit.tn/greencampus")
                .equipe(cloudInnovators)
                .build());

        annonceRepository.save(Annonce.builder()
                .titre("Ouverture officielle du Hackathon ESPRIT 2026")
                .message("Les inscriptions d'équipes et dépôts de projets sont ouverts. Pensez à préparer votre pitch de 5 minutes.")
                .type(TypeAnnonce.INFO)
                .competition(aiHackathon)
                .build());

        competitionRepository.save(Competition.builder()
                .titre("CyberSecurity CTF ESPRIT")
                .description("Capture The Flag universitaire : sécurité web, cryptographie, réseau et forensic.")
                .dateDebut(now.plusDays(14).withHour(10).withMinute(0))
                .dateFin(now.plusDays(15).withHour(17).withMinute(0))
                .tailleEquipeMin(2)
                .tailleEquipeMax(4)
                .nbEquipesMax(12)
                .coefInnovation(0.30)
                .coefTechnique(0.50)
                .coefPitch(0.20)
                .statut(StatutCompetition.PLANIFIEE)
                .evenementId(2L)
                .build());

        log.info("Données initiales de démonstration créées pour competitionEquipe (2 compétitions, 2 équipes, 2 projets).");
    }
}
