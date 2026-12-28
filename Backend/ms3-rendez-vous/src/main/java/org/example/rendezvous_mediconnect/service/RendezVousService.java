package org.example.rendezvous_mediconnect.service;

import org.example.rendezvous_mediconnect.api.dto.RendezVousResponse;
import org.example.rendezvous_mediconnect.api.dto.RendezVousUpdateRequest;
import org.example.rendezvous_mediconnect.api.dto.ReservationRequest;
import org.example.rendezvous_mediconnect.api.dto.StatutRequest;
import org.example.rendezvous_mediconnect.api.dto.TraitementsPatientResponse;
import org.example.rendezvous_mediconnect.client.TreatmentClient;
import org.example.rendezvous_mediconnect.domain.Creneau;
import org.example.rendezvous_mediconnect.domain.Medecin;
import org.example.rendezvous_mediconnect.domain.RendezVous;
import org.example.rendezvous_mediconnect.domain.StatutRendezVous;
import org.example.rendezvous_mediconnect.producer.RendezVousProducer;
import org.example.rendezvous_mediconnect.repository.CreneauRepository;
import org.example.rendezvous_mediconnect.repository.MedecinRepository;
import org.example.rendezvous_mediconnect.repository.RendezVousRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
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
    private final RendezVousProducer rendezVousProducer;
    private final TreatmentClient treatmentClient;

    public RendezVousService(RendezVousRepository rendezVousRepository,
                             CreneauRepository creneauRepository,
                             MedecinRepository medecinRepository,
                             RendezVousProducer rendezVousProducer,
                             TreatmentClient treatmentClient) {
        this.rendezVousRepository = rendezVousRepository;
        this.creneauRepository = creneauRepository;
        this.medecinRepository = medecinRepository;
        this.rendezVousProducer = rendezVousProducer;
        this.treatmentClient = treatmentClient;
    }

    @Transactional
    public RendezVousResponse reserve(ReservationRequest request, String patientId) {
        log.debug("Demande de réservation reçue pour le créneau {}", request.creneauId());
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
        RendezVous rendezVous = new RendezVous(patientId, request.motif().trim(),
                LocalDateTime.now(TUNIS), creneau);
        RendezVous saved = rendezVousRepository.save(rendezVous);

        // Publication asynchrone RabbitMQ vers MS4 et MS7
        rendezVousProducer.publierReservation(saved);

        log.info("Rendez-vous {} créé pour le créneau {} par le patient {}", saved.getId(), creneau.getId(), patientId);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<RendezVousResponse> findAll(String userId, Authentication auth) {
        List<RendezVous> all = rendezVousRepository.findAll();

        if (hasRole(auth, "ADMIN")) {
            return all.stream().map(RendezVousService::toResponse).toList();
        }
        if (hasRole(auth, "PATIENT")) {
            return all.stream()
                    .filter(rdv -> userId.equals(rdv.getPatientId()))
                    .map(RendezVousService::toResponse)
                    .toList();
        }
        if (hasRole(auth, "MEDECIN")) {
            return all.stream()
                    .filter(rdv -> rdv.getCreneau() != null
                            && rdv.getCreneau().getMedecin() != null
                            && userId.equals(rdv.getCreneau().getMedecin().getUserId()))
                    .map(RendezVousService::toResponse)
                    .toList();
        }
        throw new AccessDeniedException("Rôle non autorisé pour lister les rendez-vous.");
    }

    @Transactional(readOnly = true)
    public RendezVousResponse findById(Long id, String userId, Authentication auth) {
        RendezVous rendezVous = requireRendezVous(id);
        checkAccess(rendezVous, userId, auth);
        return toResponse(rendezVous);
    }

    @Transactional
    public RendezVousResponse update(Long id, RendezVousUpdateRequest request, String userId, Authentication auth) {
        RendezVous rendezVous = requireRendezVous(id);
        checkAccess(rendezVous, userId, auth);

        if (rendezVous.getStatut() == StatutRendezVous.ANNULE || rendezVous.getStatut() == StatutRendezVous.HONORE) {
            throw new BusinessRuleException("Un rendez-vous annulé ou honoré ne peut plus être modifié.");
        }
        rendezVous.updateMotif(request.motif().trim());
        return toResponse(rendezVous);
    }

    @Transactional
    public RendezVousResponse changeStatus(Long id, StatutRequest request, String userId, Authentication auth) {
        log.debug("Changement de statut demandé pour le rendez-vous {} vers {}", id, request.statut());
        RendezVous initial = requireRendezVous(id);
        checkAccess(initial, userId, auth);

        if (request.statut() == StatutRendezVous.ANNULE) {
            throw new BusinessRuleException("Utilisez PATCH /api/appointments/{id}/cancel pour annuler.");
        }

        medecinRepository.findByIdForUpdate(initial.getCreneau().getMedecin().getId())
                .orElseThrow(() -> new NotFoundException("Médecin introuvable."));
        RendezVous rendezVous = rendezVousRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("Rendez-vous introuvable : " + id));
        StatutRendezVous current = rendezVous.getStatut();
        if (current == request.statut()) return toResponse(rendezVous);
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
            throw new BusinessRuleException("Seul un rendez-vous confirmé peut revenir au statut réservé.");
        }
        rendezVous.setStatut(request.statut());
        return toResponse(rendezVous);
    }

    @Transactional
    public RendezVousResponse cancel(Long id, String userId, Authentication auth) {
        log.debug("Annulation demandée pour le rendez-vous {}", id);
        RendezVous initial = requireRendezVous(id);
        checkAccess(initial, userId, auth);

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

        // Publication asynchrone RabbitMQ vers MS4 et MS7
        rendezVousProducer.publierAnnulation(rendezVous);


        return toResponse(rendezVous);
    }
    // Appel synchrone OpenFeign vers MS4 avec tolérance aux pannes
    public TraitementsPatientResponse getPatientTreatments(String patientId) {
        try {
            return new TraitementsPatientResponse(treatmentClient.getTreatmentsByPatient(patientId), null);
        } catch (Exception e) {
            log.warn("MS4 indisponible : {}", e.getMessage());
            return new TraitementsPatientResponse(List.of(), "Traitements indisponibles");
        }
    }
    private boolean hasRole(Authentication auth, String role) {
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_" + role));
    }
    private void checkAccess(RendezVous rdv, String userId, Authentication auth) {
        if (hasRole(auth, "ADMIN")) {
            return;
        }
        if (hasRole(auth, "PATIENT") && userId.equals(rdv.getPatientId())) {
            return;
        }
        if (hasRole(auth, "MEDECIN")
                && rdv.getCreneau() != null
                && rdv.getCreneau().getMedecin() != null
                && userId.equals(rdv.getCreneau().getMedecin().getUserId())) {
            return;
        }
        throw new AccessDeniedException("Accès refusé : ce rendez-vous ne vous appartient pas.");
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