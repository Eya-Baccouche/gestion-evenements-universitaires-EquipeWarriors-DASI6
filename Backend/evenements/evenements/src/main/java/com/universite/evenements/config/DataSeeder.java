package com.universite.evenements.config;

import com.universite.evenements.entity.DetailEvenement;
import com.universite.evenements.entity.Evenement;
import com.universite.evenements.enums.NiveauPublic;
import com.universite.evenements.enums.StatutEvenement;
import com.universite.evenements.enums.TypeEvenement;
import com.universite.evenements.repository.EvenementRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Component
@Profile("!test")
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements ApplicationRunner {

    private final EvenementRepository evenementRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (evenementRepository.count() > 0) {
            return;
        }

        LocalDateTime now = LocalDateTime.now().withSecond(0).withNano(0);

        Evenement hackathonAi = new Evenement();
        hackathonAi.setTitre("ESPRIT AI & Cloud Hackathon 2026");
        hackathonAi.setDescription("48h d'innovation autour des agents IA et architectures cloud sur le campus ESPRIT.");
        hackathonAi.setType(TypeEvenement.HACKATHON);
        hackathonAi.setDateDebut(now.plusDays(7).withHour(9).withMinute(0));
        hackathonAi.setDateFin(now.plusDays(9).withHour(18).withMinute(0));
        hackathonAi.setSalleId(5L);
        hackathonAi.setOrganisateurId(1L);
        hackathonAi.setCapacite(150);
        hackathonAi.setStatut(StatutEvenement.PUBLIE);
        DetailEvenement detailAi = new DetailEvenement();
        detailAi.setLangue("Français");
        detailAi.setNiveau(NiveauPublic.TOUS_NIVEAUX);
        detailAi.setNbTables(12);
        detailAi.setNbStands(4);
        detailAi.setMaterielsDemandes(new ArrayList<>(List.of("Kit IoT", "Projecteur HD", "Micro sans fil")));
        detailAi.setHashtags(new ArrayList<>(List.of("#ESPRIT", "#AI", "#Hackathon")));
        hackathonAi.setDetail(detailAi);

        Evenement ctf = new Evenement();
        ctf.setTitre("CyberSecurity CTF ESPRIT");
        ctf.setDescription("Compétition Capture The Flag universitaire : web, réseau, cryptographie et forensic.");
        ctf.setType(TypeEvenement.HACKATHON);
        ctf.setDateDebut(now.plusDays(14).withHour(10).withMinute(0));
        ctf.setDateFin(now.plusDays(15).withHour(17).withMinute(0));
        ctf.setSalleId(2L);
        ctf.setOrganisateurId(1L);
        ctf.setCapacite(120);
        ctf.setStatut(StatutEvenement.PUBLIE);
        DetailEvenement detailCtf = new DetailEvenement();
        detailCtf.setLangue("Français");
        detailCtf.setNiveau(NiveauPublic.INTERMEDIAIRE);
        detailCtf.setNbTables(10);
        detailCtf.setNbStands(2);
        detailCtf.setHashtags(new ArrayList<>(List.of("#ESPRIT", "#CyberSecurity", "#CTF")));
        ctf.setDetail(detailCtf);

        Evenement forum = new Evenement();
        forum.setTitre("Forum Entreprises & Carrières ESPRIT");
        forum.setDescription("Rencontre annuelle entre étudiants ingénieurs et entreprises partenaires pour stages et PFE.");
        forum.setType(TypeEvenement.FORUM);
        forum.setDateDebut(now.plusDays(20).withHour(9).withMinute(0));
        forum.setDateFin(now.plusDays(20).withHour(17).withMinute(0));
        forum.setSalleId(1L);
        forum.setOrganisateurId(1L);
        forum.setCapacite(250);
        forum.setStatut(StatutEvenement.PUBLIE);
        DetailEvenement detailForum = new DetailEvenement();
        detailForum.setLangue("Français");
        detailForum.setNiveau(NiveauPublic.TOUS_NIVEAUX);
        detailForum.setNbStands(8);
        detailForum.setHashtags(new ArrayList<>(List.of("#ESPRIT", "#Carrières", "#Forum")));
        forum.setDetail(detailForum);

        Evenement atelier = new Evenement();
        atelier.setTitre("Atelier Microservices & Cloud Native");
        atelier.setDescription("Atelier pratique Spring Cloud, Docker, Keycloak et déploiement Azure.");
        atelier.setType(TypeEvenement.ATELIER);
        atelier.setDateDebut(now.plusDays(25).withHour(14).withMinute(0));
        atelier.setDateFin(now.plusDays(25).withHour(17).withMinute(30));
        atelier.setSalleId(3L);
        atelier.setOrganisateurId(1L);
        atelier.setCapacite(40);
        atelier.setStatut(StatutEvenement.BROUILLON);
        DetailEvenement detailAtelier = new DetailEvenement();
        detailAtelier.setLangue("Français");
        detailAtelier.setNiveau(NiveauPublic.AVANCE);
        detailAtelier.setHashtags(new ArrayList<>(List.of("#SpringCloud", "#Docker", "#Azure")));
        atelier.setDetail(detailAtelier);

        evenementRepository.saveAll(List.of(hackathonAi, ctf, forum, atelier));
        log.info("Données initiales de démonstration créées pour evenements-service (4 événements).");
    }
}
