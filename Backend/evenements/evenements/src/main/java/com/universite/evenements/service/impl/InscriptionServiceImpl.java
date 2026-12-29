package com.universite.evenements.service.impl;

import com.universite.evenements.dto.InscriptionRequest;
import com.universite.evenements.dto.InscriptionResponse;
import com.universite.evenements.entity.Evenement;
import com.universite.evenements.entity.Inscription;
import com.universite.evenements.enums.StatutEvenement;
import com.universite.evenements.enums.StatutInscription;
import com.universite.evenements.exception.ConflictException;
import com.universite.evenements.exception.NotFoundException;
import com.universite.evenements.messaging.EvenementEventProducer;
import com.universite.evenements.repository.EvenementRepository;
import com.universite.evenements.repository.InscriptionRepository;
import com.universite.evenements.service.InscriptionService;
import com.universite.evenements.util.QrCodeSecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class InscriptionServiceImpl implements InscriptionService {

    private final InscriptionRepository inscriptionRepository;
    private final EvenementRepository evenementRepository;
    private final EvenementEventProducer evenementEventProducer;

    @Override
    public InscriptionResponse inscrire(Long evenementId, InscriptionRequest request) {
        Evenement evenement = evenementRepository.findByIdWithLock(evenementId)
                .orElseThrow(() -> new NotFoundException("Événement introuvable avec l'id : " + evenementId));

        if (evenement.getStatut() != StatutEvenement.PUBLIE) {
            throw new ConflictException("Les inscriptions ne sont ouvertes que pour les événements PUBLIÉS.");
        }

        Optional<Inscription> existanteOpt = inscriptionRepository
                .findByEvenementIdAndParticipantId(evenementId, request.getParticipantId());
        if (existanteOpt.isPresent() && existanteOpt.get().getStatut() != StatutInscription.ANNULEE) {
            throw new ConflictException("Ce participant est déjà inscrit à cet événement.");
        }

        long nombreInscrits = inscriptionRepository
                .countByEvenementIdAndStatut(evenementId, StatutInscription.CONFIRMEE);
        if (nombreInscrits >= evenement.getCapacite()) {
            throw new ConflictException("Capacité maximale atteinte.");
        }

        Inscription inscription;
        if (existanteOpt.isPresent()) {
            inscription = existanteOpt.get();
            inscription.setStatut(StatutInscription.CONFIRMEE);
            inscription.setDate(LocalDateTime.now());
            inscription.setPresent(false);
            inscription.setDateCheckIn(null);
            inscription.setQrCode(QrCodeSecurityUtil.genererCodeHache(evenement.getId(), request.getParticipantId()));
        } else {
            inscription = new Inscription();
            inscription.setEvenement(evenement);
            inscription.setParticipantId(request.getParticipantId());
        }

        Inscription saved = inscriptionRepository.save(inscription);
        evenementEventProducer.publierInscriptionValidee(saved);
        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<InscriptionResponse> listerParEvenement(Long evenementId) {
        if (!evenementRepository.existsById(evenementId)) {
            throw new NotFoundException("Événement introuvable avec l'id : " + evenementId);
        }
        return inscriptionRepository.findByEvenementId(evenementId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public InscriptionResponse getById(Long id) {
        return toResponse(findOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public InscriptionResponse getByEvenementAndParticipant(Long evenementId, Long participantId) {
        Inscription inscription = inscriptionRepository
                .findByEvenementIdAndParticipantId(evenementId, participantId)
                .orElseThrow(() -> new NotFoundException(
                        "Inscription introuvable pour l'événement " + evenementId + " et le participant " + participantId));
        return toResponse(inscription);
    }

    @Override
    public void annuler(Long id) {
        Inscription inscription = findOrThrow(id);

        if (inscription.getStatut() == StatutInscription.ANNULEE) {
            throw new ConflictException("Cette inscription est déjà annulée.");
        }

        inscription.setStatut(StatutInscription.ANNULEE);
        inscriptionRepository.save(inscription);
    }

    private Inscription findOrThrow(Long id) {
        return inscriptionRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Inscription introuvable avec l'id : " + id));
    }

    private InscriptionResponse toResponse(Inscription i) {
        Evenement e = i.getEvenement();
        return InscriptionResponse.builder()
                .id(i.getId())
                .participantId(i.getParticipantId())
                .statut(i.getStatut())
                .date(i.getDate())
                .qrCode(i.getQrCode())
                .present(i.getPresent())
                .dateCheckIn(i.getDateCheckIn())
                .evenementId(e != null ? e.getId() : null)
                .evenementTitre(e != null ? e.getTitre() : null)
                .evenementDateDebut(e != null ? e.getDateDebut() : null)
                .evenementDateFin(e != null ? e.getDateFin() : null)
                .build();
    }

    @Override
    public InscriptionResponse checkIn(String qrCode) {
        Inscription inscription = inscriptionRepository.findByQrCode(qrCode)
                .orElseThrow(() -> new NotFoundException("QR code inconnu."));

        if (inscription.getStatut() == StatutInscription.ANNULEE) {
            throw new ConflictException("Cette inscription est annulée.");
        }
        if (Boolean.TRUE.equals(inscription.getPresent())) {
            throw new ConflictException("La présence est déjà enregistrée.");
        }

        inscription.setPresent(true);
        inscription.setDateCheckIn(LocalDateTime.now());
        Inscription saved = inscriptionRepository.save(inscription);
        evenementEventProducer.publierPresence(saved);
        return toResponse(saved);
    }
}
