package org.example.rendezvous_mediconnect.service;

import org.example.rendezvous_mediconnect.api.dto.CreneauRequest;
import org.example.rendezvous_mediconnect.api.dto.CreneauResponse;
import org.example.rendezvous_mediconnect.domain.Creneau;
import org.example.rendezvous_mediconnect.domain.Medecin;
import org.example.rendezvous_mediconnect.repository.CreneauRepository;
import org.example.rendezvous_mediconnect.repository.MedecinRepository;
import org.example.rendezvous_mediconnect.security.UtilisateurConnecte;
import org.example.rendezvous_mediconnect.repository.RendezVousRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

@Service
public class CreneauService {
    private static final ZoneId TUNIS = ZoneId.of("Africa/Tunis");

    private final CreneauRepository creneauRepository;
    private final MedecinRepository medecinRepository;
    private final RendezVousRepository rendezVousRepository;
    private final UtilisateurConnecte utilisateur;

    public CreneauService(CreneauRepository creneauRepository, MedecinRepository medecinRepository,
                          RendezVousRepository rendezVousRepository, UtilisateurConnecte utilisateur) {
        this.creneauRepository = creneauRepository;
        this.medecinRepository = medecinRepository;
        this.rendezVousRepository = rendezVousRepository;
        this.utilisateur = utilisateur;
    }

    @Transactional(readOnly = true)
    public List<CreneauResponse> findByMedecin(Long medecinId) {
        if (!medecinRepository.existsById(medecinId)) throw new NotFoundException("Médecin introuvable : " + medecinId);
        return creneauRepository.findByMedecinIdOrderByDebutAsc(medecinId).stream().map(CreneauService::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public CreneauResponse findById(Long id) {
        return toResponse(requireCreneau(id));
    }

    @Transactional
    public CreneauResponse create(Long medecinId, CreneauRequest request) {
        validateDates(request.debut(), request.fin());
        Medecin medecin = lockDoctor(medecinId);
        utilisateur.verifierMedecin(medecin.getUserId());
        ensureNoSlotOverlap(medecinId, request.debut(), request.fin(), null);
        return toResponse(creneauRepository.save(new Creneau(request.debut(), request.fin(), medecin)));
    }

    @Transactional
    public CreneauResponse update(Long id, CreneauRequest request) {
        validateDates(request.debut(), request.fin());
        Creneau initial = requireCreneau(id);
        utilisateur.verifierMedecin(initial.getMedecin().getUserId());
        lockDoctor(initial.getMedecin().getId());
        Creneau creneau = creneauRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("Créneau introuvable : " + id));
        if (!creneau.isDisponible() || rendezVousRepository.existsByCreneauId(id)) {
            throw new BusinessRuleException("Un créneau ayant déjà été réservé ne peut pas être modifié.");
        }
        ensureNoSlotOverlap(creneau.getMedecin().getId(), request.debut(), request.fin(), id);
        creneau.update(request.debut(), request.fin());
        return toResponse(creneau);
    }

    @Transactional
    public void delete(Long id) {
        Creneau initial = requireCreneau(id);
        lockDoctor(initial.getMedecin().getId());
        Creneau creneau = creneauRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("Créneau introuvable : " + id));
        if (!creneau.isDisponible() || rendezVousRepository.existsByCreneauId(id)) {
            throw new BusinessRuleException("Un créneau réservé ou conservé dans l'historique ne peut pas être supprimé.");
        }
        creneauRepository.delete(creneau);
    }

    public Creneau requireCreneau(Long id) {
        return creneauRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Créneau introuvable : " + id));
    }

    private Medecin lockDoctor(Long medecinId) {
        return medecinRepository.findByIdForUpdate(medecinId)
                .orElseThrow(() -> new NotFoundException("Médecin introuvable : " + medecinId));
    }

    private void validateDates(LocalDateTime debut, LocalDateTime fin) {
        if (debut == null || fin == null || !debut.isBefore(fin)) {
            throw new BusinessRuleException("La date de début doit précéder la date de fin.");
        }
        if (!debut.isAfter(LocalDateTime.now(TUNIS))) {
            throw new BusinessRuleException("Un créneau doit commencer dans le futur.");
        }
    }

    private void ensureNoSlotOverlap(Long medecinId, LocalDateTime debut, LocalDateTime fin, Long excludeId) {
        boolean overlaps = creneauRepository.findByMedecinIdOrderByDebutAsc(medecinId).stream()
                .filter(creneau -> excludeId == null || !creneau.getId().equals(excludeId))
                .anyMatch(creneau -> debut.isBefore(creneau.getFin()) && fin.isAfter(creneau.getDebut()));
        if (overlaps) throw new BusinessRuleException("Les créneaux d'un même médecin ne peuvent pas se chevaucher.");
    }

    public static CreneauResponse toResponse(Creneau creneau) {
        return new CreneauResponse(creneau.getId(), creneau.getMedecin().getId(), creneau.getDebut(),
                creneau.getFin(), creneau.isDisponible());
    }
}
