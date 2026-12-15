package com.warriors.feedback.config;

import com.warriors.feedback.feedback.model.Avis;
import com.warriors.feedback.feedback.repository.AvisRepository;
import com.warriors.feedback.intervenants.model.Affectation;
import com.warriors.feedback.intervenants.model.Intervenant;
import com.warriors.feedback.intervenants.model.RoleAffectation;
import com.warriors.feedback.intervenants.repository.AffectationRepository;
import com.warriors.feedback.intervenants.repository.IntervenantRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@Profile("!test")
public class DataSeeder implements ApplicationRunner {

    private final IntervenantRepository intervenantRepository;
    private final AffectationRepository affectationRepository;
    private final AvisRepository avisRepository;

    public DataSeeder(IntervenantRepository intervenantRepository,
                      AffectationRepository affectationRepository,
                      AvisRepository avisRepository) {
        this.intervenantRepository = intervenantRepository;
        this.affectationRepository = affectationRepository;
        this.avisRepository = avisRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (intervenantRepository.count() == 0) {
            Intervenant i1 = new Intervenant();
            i1.setNom("Dr. Sami Ben Ali");
            i1.setFonction("Professeur IA & Cloud — ESPRIT");
            i1.setDisponibilites("Lundi - Vendredi, 09h00 - 17h00");

            Intervenant i2 = new Intervenant();
            i2.setNom("Ing. Meriem Gharbi");
            i2.setFonction("Lead DevOps & Sécurité — Sofrecom");
            i2.setDisponibilites("Jeudi - Samedi, 10h00 - 18h00");

            Intervenant i3 = new Intervenant();
            i3.setNom("Karim Trabelsi");
            i3.setFonction("Architecte Microservices — Vermeg");
            i3.setDisponibilites("Mercredi & Vendredi, 14h00 - 18h00");

            List<Intervenant> saved = intervenantRepository.saveAll(List.of(i1, i2, i3));

            if (affectationRepository.count() == 0) {
                Affectation a1 = new Affectation();
                a1.setIntervenantId(saved.get(0).getId());
                a1.setEvenementId(1L);
                a1.setRole(RoleAffectation.JURY);

                Affectation a2 = new Affectation();
                a2.setIntervenantId(saved.get(1).getId());
                a2.setEvenementId(2L);
                a2.setRole(RoleAffectation.CONFERENCIER);

                affectationRepository.saveAll(List.of(a1, a2));
            }
        }

        if (avisRepository.count() == 0) {
            Avis avis1 = new Avis();
            avis1.setEvenementId(1L);
            avis1.setParticipantId(124L);
            avis1.setNote(5);
            avis1.setCommentaire("Excellente organisation du hackathon, mentorat de grande qualité !");

            Avis avis2 = new Avis();
            avis2.setEvenementId(2L);
            avis2.setParticipantId(125L);
            avis2.setNote(4);
            avis2.setCommentaire("Challenges cybersécurité très enrichissants et bien équilibrés.");

            avisRepository.saveAll(List.of(avis1, avis2));
        }
    }
}
