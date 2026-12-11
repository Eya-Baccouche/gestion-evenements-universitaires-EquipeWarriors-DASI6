package com.universite.evenements.service.impl;

import com.universite.evenements.client.PlanningClient;
import com.universite.evenements.dto.DetailEvenementRequest;
import com.universite.evenements.dto.DetailEvenementResponse;
import com.universite.evenements.dto.EvenementRequest;
import com.universite.evenements.dto.EvenementResponse;
import com.universite.evenements.dto.PlanningDisponibiliteResponse;
import com.universite.evenements.entity.DetailEvenement;
import com.universite.evenements.entity.Evenement;
import com.universite.evenements.enums.StatutEvenement;
import com.universite.evenements.enums.StatutInscription;
import com.universite.evenements.enums.TypeEvenement;
import com.universite.evenements.exception.ConflictException;
import com.universite.evenements.exception.NotFoundException;
import com.universite.evenements.messaging.EvenementEventProducer;
import com.universite.evenements.repository.EvenementRepository;
import com.universite.evenements.repository.InscriptionRepository;
import com.universite.evenements.service.EvenementService;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class EvenementServiceImpl implements EvenementService {

    private final EvenementRepository evenementRepository;
    private final InscriptionRepository inscriptionRepository;
    private final PlanningClient planningClient;
    private final EvenementEventProducer evenementEventProducer;

    @Override
    public EvenementResponse creer(EvenementRequest request) {
        Evenement e = new Evenement();
        appliquerRequest(e, request);
        Evenement saved = evenementRepository.save(e);
        evenementEventProducer.publierEvenementCree(saved);
        if (saved.getType() == TypeEvenement.HACKATHON) {
            evenementEventProducer.publierHackathonCree(saved);
        }
        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<EvenementResponse> listerTous() {
        return evenementRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<EvenementResponse> filtrer(TypeEvenement type, StatutEvenement statut) {
        List<Evenement> liste;

        if (type != null && statut != null) {
            liste = evenementRepository.findByTypeAndStatut(type, statut);
        } else if (type != null) {
            liste = evenementRepository.findByType(type);
        } else if (statut != null) {
            liste = evenementRepository.findByStatut(statut);
        } else {
            liste = evenementRepository.findAll();
        }

        return liste.stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public EvenementResponse getById(Long id) {
        return toResponse(findOrThrow(id));
    }

    @Override
    public EvenementResponse modifier(Long id, EvenementRequest request) {
        Evenement e = findOrThrow(id);

        if (e.getStatut() != StatutEvenement.BROUILLON) {
            throw new ConflictException("Seul un événement en statut BROUILLON peut être modifié.");
        }

        appliquerRequest(e, request);
        return toResponse(evenementRepository.save(e));
    }

    @Override
    public EvenementResponse publier(Long id) {
        Evenement e = findOrThrow(id);

        if (e.getStatut() == StatutEvenement.PUBLIE) {
            throw new ConflictException("L'événement est déjà publié.");
        }
        if (e.getStatut() == StatutEvenement.ANNULE) {
            throw new ConflictException("Un événement annulé ne peut pas être publié.");
        }
        if (e.getStatut() == StatutEvenement.TERMINE) {
            throw new ConflictException("Un événement terminé ne peut pas être republié.");
        }

        if (e.getSalleId() != null) {
            PlanningDisponibiliteResponse reponse;
            try {
                reponse = planningClient.verifierDisponibilite(
                        e.getSalleId(), e.getDateDebut(), e.getDateFin(), e.getId());
            } catch (FeignException.NotFound ex) {
                throw new NotFoundException("Salle introuvable dans le service Planning (id : " + e.getSalleId() + ").");
            } catch (Exception ex) {
                log.error("Erreur appel OpenFeign planning-service : {}", ex.getMessage(), ex);
                throw new ConflictException("Impossible de vérifier la disponibilité de la salle auprès du service Planning.");
            }
            if (reponse == null || !reponse.isDisponible()) {
                String motif = (reponse != null && reponse.getMessage() != null)
                        ? reponse.getMessage()
                        : "La salle demandée n'est pas disponible sur ce créneau.";
                throw new ConflictException(motif);
            }
        }

        e.setStatut(StatutEvenement.PUBLIE);
        return toResponse(evenementRepository.save(e));
    }

    @Override
    public EvenementResponse annuler(Long id) {
        Evenement e = findOrThrow(id);

        if (e.getStatut() == StatutEvenement.ANNULE) {
            throw new ConflictException("L'événement est déjà annulé.");
        }
        if (e.getStatut() == StatutEvenement.TERMINE) {
            throw new ConflictException("Un événement terminé ne peut pas être annulé.");
        }

        e.setStatut(StatutEvenement.ANNULE);
        return toResponse(evenementRepository.save(e));
    }

    @Override
    public EvenementResponse terminer(Long id) {
        Evenement e = findOrThrow(id);

        if (e.getStatut() == StatutEvenement.TERMINE) {
            throw new ConflictException("L'événement est déjà terminé.");
        }
        if (e.getStatut() != StatutEvenement.PUBLIE) {
            throw new ConflictException("Seul un événement PUBLIÉ peut être terminé.");
        }

        e.setStatut(StatutEvenement.TERMINE);
        return toResponse(evenementRepository.save(e));
    }

    private Evenement findOrThrow(Long id) {
        return evenementRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Événement introuvable avec l'id : " + id));
    }

    private void appliquerRequest(Evenement e, EvenementRequest req) {
        e.setTitre(req.getTitre());
        e.setDescription(req.getDescription());
        e.setType(req.getType());
        e.setDateDebut(req.getDateDebut());
        e.setDateFin(req.getDateFin());
        e.setSalleId(req.getSalleId());
        e.setOrganisateurId(req.getOrganisateurId());
        e.setCapacite(req.getCapacite());

        if (req.getDetail() != null) {
            DetailEvenementRequest dReq = req.getDetail();
            DetailEvenement d = e.getDetail();
            if (d == null) {
                d = new DetailEvenement();
            }
            d.setLangue(dReq.getLangue());
            d.setNiveau(dReq.getNiveau());
            d.setNbTables(dReq.getNbTables());
            d.setNbStands(dReq.getNbStands());

            if (dReq.getMaterielsDemandes() != null) {
                d.setMaterielsDemandes(new ArrayList<>(dReq.getMaterielsDemandes()));
            }
            if (dReq.getHashtags() != null) {
                d.setHashtags(new ArrayList<>(dReq.getHashtags()));
            }
            e.setDetail(d);
        }
    }

    private EvenementResponse toResponse(Evenement e) {
        long inscrits = inscriptionRepository
                .countByEvenementIdAndStatut(e.getId(), StatutInscription.CONFIRMEE);

        DetailEvenementResponse detailResp = null;
        if (e.getDetail() != null) {
            DetailEvenement d = e.getDetail();
            detailResp = DetailEvenementResponse.builder()
                    .id(d.getId())
                    .langue(d.getLangue())
                    .niveau(d.getNiveau())
                    .nbTables(d.getNbTables())
                    .nbStands(d.getNbStands())
                    .materielsDemandes(d.getMaterielsDemandes())
                    .hashtags(d.getHashtags())
                    .build();
        }

        return EvenementResponse.builder()
                .id(e.getId())
                .titre(e.getTitre())
                .description(e.getDescription())
                .type(e.getType())
                .dateDebut(e.getDateDebut())
                .dateFin(e.getDateFin())
                .salleId(e.getSalleId())
                .organisateurId(e.getOrganisateurId())
                .capacite(e.getCapacite())
                .statut(e.getStatut())
                .materielRestitue(e.getMaterielRestitue())
                .nombreInscrits(inscrits)
                .detail(detailResp)
                .build();
    }
}
