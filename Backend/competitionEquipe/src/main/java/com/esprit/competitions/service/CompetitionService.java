package com.esprit.competitions.service;

import com.esprit.competitions.client.EvenementClient;
import com.esprit.competitions.dto.CompetitionDTO;
import com.esprit.competitions.dto.CompetitionTermineeEvent;
import com.esprit.competitions.dto.EvenementDTO;
import com.esprit.competitions.dto.InscriptionDTO;
import com.esprit.competitions.entity.*;
import com.esprit.competitions.producer.CompetitionProducer;
import com.esprit.competitions.repository.CompetitionRepository;
import com.esprit.competitions.repository.EquipeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class CompetitionService {

    private final CompetitionRepository competitionRepository;
    private final EquipeRepository equipeRepository;
    private final EvenementClient evenementClient;
    private final CompetitionProducer competitionProducer;

    public List<Competition> getAllCompetitions() {
        return competitionRepository.findAll();
    }

    public Competition getCompetitionById(Long id) {
        return competitionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Compétition non trouvée avec l'ID : " + id));
    }

    @Transactional
    public Competition createCompetition(CompetitionDTO dto) {
        log.info("Création de la compétition '{}' pour l'événement ID: {}", dto.getTitre(), dto.getEvenementId());

        Competition competition = Competition.builder()
                .titre(dto.getTitre())
                .description(dto.getDescription())
                .dateDebut(dto.getDateDebut())
                .dateFin(dto.getDateFin())
                .tailleEquipeMin(dto.getTailleEquipeMin())
                .tailleEquipeMax(dto.getTailleEquipeMax())
                .nbEquipesMax(dto.getNbEquipesMax())
                .coefInnovation(dto.getCoefInnovation() != null ? dto.getCoefInnovation() : 0.35)
                .coefTechnique(dto.getCoefTechnique() != null ? dto.getCoefTechnique() : 0.40)
                .coefPitch(dto.getCoefPitch() != null ? dto.getCoefPitch() : 0.25)
                .statut(dto.getStatut() != null ? dto.getStatut() : StatutCompetition.INSCRIPTION_OUVERTE)
                .evenementId(dto.getEvenementId())
                .build();

        return competitionRepository.save(competition);
    }

    @Transactional
    public Competition changerStatut(Long id, StatutCompetition nouveauStatut) {
        Competition competition = getCompetitionById(id);
        competition.setStatut(nouveauStatut);
        if (nouveauStatut == StatutCompetition.TERMINEE && competition.getDateCloture() == null) {
            competition.setDateCloture(LocalDateTime.now());
        }
        return competitionRepository.save(competition);
    }

    @Transactional
    public Competition cloturerCompetition(Long id) {
        Competition competition = getCompetitionById(id);

        if (competition.getStatut() == StatutCompetition.TERMINEE) {
            throw new IllegalStateException("La compétition '" + competition.getTitre() + "' est déjà clôturée.");
        }

        LocalDateTime dateCloture = LocalDateTime.now();
        competition.setStatut(StatutCompetition.TERMINEE);
        competition.setDateCloture(dateCloture);
        competitionRepository.save(competition);

        // Récupérer le classement des équipes
        List<Equipe> equipesClassees = equipeRepository.findByCompetitionIdOrderByScoreFinalDesc(id);

        Long equipeGagnanteId = null;
        String nomEquipeGagnante = null;
        List<Long> participantIds = new ArrayList<>();

        if (!equipesClassees.isEmpty()) {
            Equipe gagnante = equipesClassees.get(0);
            equipeGagnanteId = gagnante.getId();
            nomEquipeGagnante = gagnante.getNom();
            participantIds = gagnante.getMembres().stream()
                    .map(MembreEquipe::getUserId)
                    .toList();
        }
        // 1. Préparer l'objet JSON à envoyer à RabbitMQ
        CompetitionTermineeEvent event = CompetitionTermineeEvent.builder()
                .competitionId(competition.getId())
                .titre(competition.getTitre())
                .evenementId(competition.getEvenementId())
                .dateCloture(dateCloture)
                .equipeGagnanteId(equipeGagnanteId)
                .nomEquipeGagnante(nomEquipeGagnante)
                .participantIds(participantIds)
                .build();

// 2. Publier dans RabbitMQ (asynchrone : ne bloque pas la réponse)
        competitionProducer.envoyerCompetitionGagnee(event);

        log.info("Compétition '{}' (ID: {}) clôturée avec succès. Vainqueur: '{}' (ID: {})",
                competition.getTitre(), competition.getId(), nomEquipeGagnante, equipeGagnanteId);

        return competition;
    }

    public List<EvenementDTO> getAllEvenements() {
        return evenementClient.findAll();
    }

    public EvenementDTO getEvenementById(Long id) {
        return evenementClient.findById(id);
    }

    public EvenementDTO getEvenementOfCompetition(Long competitionId) {
        Competition competition = getCompetitionById(competitionId);
        return evenementClient.findById(competition.getEvenementId());
    }

    public InscriptionDTO verifierInscriptionEtudiant(Long competitionId, Long etudiantId) {
        Competition competition = getCompetitionById(competitionId);
        return evenementClient.verifierInscription(competition.getEvenementId(), etudiantId);
    }
}
