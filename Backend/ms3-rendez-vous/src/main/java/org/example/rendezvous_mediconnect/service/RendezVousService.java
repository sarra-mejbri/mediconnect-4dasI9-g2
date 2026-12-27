package org.example.rendezvous_mediconnect.service;

import org.example.rendezvous_mediconnect.api.dto.RendezVousResponse;
import org.example.rendezvous_mediconnect.api.dto.RendezVousUpdateRequest;
import org.example.rendezvous_mediconnect.api.dto.ReservationRequest;
import org.example.rendezvous_mediconnect.api.dto.StatutRequest;
import org.example.rendezvous_mediconnect.domain.Creneau;
import org.example.rendezvous_mediconnect.domain.Medecin;
import org.example.rendezvous_mediconnect.domain.RendezVous;
import org.example.rendezvous_mediconnect.domain.StatutRendezVous;
import org.example.rendezvous_mediconnect.repository.CreneauRepository;
import org.example.rendezvous_mediconnect.repository.MedecinRepository;
import org.example.rendezvous_mediconnect.repository.RendezVousRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

@Service
public class RendezVousService {
    private static final ZoneId TUNIS = ZoneId.of("Africa/Tunis");
    private static final Logger log = LoggerFactory.getLogger(RendezVousService.class);

    private final RendezVousRepository rendezVousRepository;
    private final CreneauRepository creneauRepository;
    private final MedecinRepository medecinRepository;

    public RendezVousService(RendezVousRepository rendezVousRepository, CreneauRepository creneauRepository,
                             MedecinRepository medecinRepository) {
        this.rendezVousRepository = rendezVousRepository;
        this.creneauRepository = creneauRepository;
        this.medecinRepository = medecinRepository;
    }

    @Transactional
    public RendezVousResponse reserve(ReservationRequest request) {
        log.debug("Demande de réservation reçue pour le créneau {}", request.creneauId());
        String patientId = request.patientId().trim();
        Creneau initial = creneauRepository.findById(request.creneauId())
                .orElseThrow(() -> new NotFoundException("Créneau introuvable : " + request.creneauId()));

        // Every reservation for one doctor takes the same lock, including reservations on different slots.
        Medecin medecin = medecinRepository.findByIdForUpdate(initial.getMedecin().getId())
                .orElseThrow(() -> new NotFoundException("Médecin introuvable : " + initial.getMedecin().getId()));
        Creneau creneau = creneauRepository.findByIdForUpdate(request.creneauId())
                .orElseThrow(() -> new NotFoundException("Créneau introuvable : " + request.creneauId()));
        if (!creneau.getMedecin().getId().equals(medecin.getId())) {
            throw new BusinessRuleException("Le créneau n'appartient plus au médecin attendu.");
        }
        if (!creneau.isDisponible()) throw new BusinessRuleException("Ce créneau est déjà réservé.");
        if (!creneau.getDebut().isAfter(LocalDateTime.now(TUNIS))) {
            throw new BusinessRuleException("Impossible de réserver un créneau passé ou en cours.");
        }
        if (rendezVousRepository.countChevauchements(medecin.getId(), creneau.getDebut(), creneau.getFin(),
                StatutRendezVous.ANNULE, null) > 0) {
            throw new BusinessRuleException("Ce rendez-vous chevauche une réservation existante du médecin.");
        }

        creneau.setDisponible(false);
        RendezVous rendezVous = new RendezVous(patientId, request.motif().trim(), LocalDateTime.now(TUNIS), creneau);
        RendezVous saved = rendezVousRepository.save(rendezVous);
        log.info("Rendez-vous {} créé pour le créneau {}", saved.getId(), creneau.getId());
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<RendezVousResponse> findAll() {
        return rendezVousRepository.findAll().stream().map(RendezVousService::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public RendezVousResponse findById(Long id) {
        RendezVous rendezVous = requireRendezVous(id);
        return toResponse(rendezVous);
    }

    @Transactional
    public RendezVousResponse update(Long id, RendezVousUpdateRequest request) {
        RendezVous rendezVous = requireRendezVous(id);
        if (rendezVous.getStatut() == StatutRendezVous.ANNULE || rendezVous.getStatut() == StatutRendezVous.HONORE) {
            throw new BusinessRuleException("Un rendez-vous annulé ou honoré ne peut plus être modifié.");
        }
        rendezVous.updateMotif(request.motif().trim());
        return toResponse(rendezVous);
    }

    @Transactional
    public RendezVousResponse changeStatus(Long id, StatutRequest request) {
        RendezVous initial = requireRendezVous(id);
        if (request.statut() == StatutRendezVous.ANNULE) {
            throw new BusinessRuleException("Utilisez PATCH /api/appointments/{id}/cancel pour annuler.");
        }

        medecinRepository.findByIdForUpdate(initial.getCreneau().getMedecin().getId())
                .orElseThrow(() -> new NotFoundException("Médecin introuvable."));
        RendezVous rendezVous = rendezVousRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("Rendez-vous introuvable : " + id));
        StatutRendezVous current = rendezVous.getStatut();
        if (current == StatutRendezVous.ANNULE || current == StatutRendezVous.HONORE) {
            throw new BusinessRuleException("Un rendez-vous annulé ou honoré ne peut plus changer de statut.");
        }
        if (request.statut() == StatutRendezVous.CONFIRME && current != StatutRendezVous.RESERVE) {
            throw new BusinessRuleException("Seul un rendez-vous réservé peut être confirmé.");
        }
        if (request.statut() == StatutRendezVous.HONORE) {
            if (current != StatutRendezVous.CONFIRME) {
                throw new BusinessRuleException("Seul un rendez-vous confirmé peut être marqué comme honoré.");
            }
            if (rendezVous.getCreneau().getFin().isAfter(LocalDateTime.now(TUNIS))) {
                throw new BusinessRuleException("Un rendez-vous ne peut être honoré qu'après son heure de fin.");
            }
        }
        if (request.statut() == StatutRendezVous.RESERVE && current != StatutRendezVous.CONFIRME) {
            throw new BusinessRuleException("Seul un rendez-vous confirme peut revenir au statut RESERVE.");
        }
        rendezVous.setStatut(request.statut());
        return toResponse(rendezVous);
    }

    @Transactional
    public RendezVousResponse cancel(Long id) {
        RendezVous initial = requireRendezVous(id);
        medecinRepository.findByIdForUpdate(initial.getCreneau().getMedecin().getId())
                .orElseThrow(() -> new NotFoundException("Médecin introuvable."));
        Creneau creneau = creneauRepository.findByIdForUpdate(initial.getCreneau().getId())
                .orElseThrow(() -> new NotFoundException("Créneau introuvable."));
        RendezVous rendezVous = rendezVousRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("Rendez-vous introuvable : " + id));
        if (rendezVous.getStatut() == StatutRendezVous.ANNULE) return toResponse(rendezVous);
        if (rendezVous.getStatut() == StatutRendezVous.HONORE) {
            throw new BusinessRuleException("Un rendez-vous honoré ne peut pas être annulé.");
        }
        rendezVous.setStatut(StatutRendezVous.ANNULE);
        creneau.setDisponible(true);
        return toResponse(rendezVous);
    }

    private RendezVous requireRendezVous(Long id) {
        return rendezVousRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Rendez-vous introuvable : " + id));
    }

    public static RendezVousResponse toResponse(RendezVous rendezVous) {
        Creneau creneau = rendezVous.getCreneau();
        return new RendezVousResponse(rendezVous.getId(), rendezVous.getPatientId(), rendezVous.getMotif(),
                rendezVous.getStatut(), rendezVous.getCreeLe(), creneau.getId(), creneau.getDebut(),
                creneau.getFin(), creneau.getMedecin().getId(), creneau.getMedecin().getNom());
    }
}
