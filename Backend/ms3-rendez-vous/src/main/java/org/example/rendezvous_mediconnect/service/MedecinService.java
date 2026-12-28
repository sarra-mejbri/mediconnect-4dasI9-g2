package org.example.rendezvous_mediconnect.service;

import org.example.rendezvous_mediconnect.api.dto.MedecinRequest;
import org.example.rendezvous_mediconnect.api.dto.MedecinResponse;
import org.example.rendezvous_mediconnect.domain.Medecin;
import org.example.rendezvous_mediconnect.repository.CreneauRepository;
import org.example.rendezvous_mediconnect.repository.MedecinRepository;
import org.example.rendezvous_mediconnect.security.UtilisateurConnecte;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MedecinService {
    private final MedecinRepository medecinRepository;
    private final CreneauRepository creneauRepository;
    private final UtilisateurConnecte utilisateur;

    public MedecinService(MedecinRepository medecinRepository, CreneauRepository creneauRepository,
                          UtilisateurConnecte utilisateur) {
        this.medecinRepository = medecinRepository;
        this.creneauRepository = creneauRepository;
        this.utilisateur = utilisateur;
    }

    @Transactional(readOnly = true)
    public List<MedecinResponse> findAll(String specialite, String ville) {
        List<Medecin> medecins;
        if ((specialite == null || specialite.isBlank()) && (ville == null || ville.isBlank())) {
            medecins = medecinRepository.findAll();
        } else {
            medecins = medecinRepository.findBySpecialiteContainingIgnoreCaseAndVilleContainingIgnoreCase(
                    specialite == null ? "" : specialite.trim(), ville == null ? "" : ville.trim());
        }
        return medecins.stream().map(MedecinService::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public MedecinResponse findById(Long id) {
        return toResponse(requireMedecin(id));
    }

    @Transactional
    public MedecinResponse create(MedecinRequest request) {
        utilisateur.verifierMedecin(request.userId().trim());
        if (medecinRepository.existsByUserId(request.userId().trim())) {
            throw new BusinessRuleException("Un médecin avec cet identifiant existe déjà.");
        }
        return toResponse(medecinRepository.save(new Medecin(
                request.userId().trim(), request.nom().trim(), request.specialite().trim(), request.ville().trim())));
    }

    @Transactional
    public MedecinResponse update(Long id, MedecinRequest request) {
        Medecin medecin = requireMedecin(id);
        utilisateur.verifierMedecin(medecin.getUserId());
        utilisateur.verifierMedecin(request.userId().trim());
        if (medecinRepository.existsByUserIdAndIdNot(request.userId().trim(), id)) {
            throw new BusinessRuleException("Cet identifiant utilisateur est déjà associé à un médecin.");
        }
        medecin.update(request.userId().trim(), request.nom().trim(), request.specialite().trim(), request.ville().trim());
        return toResponse(medecin);
    }

    @Transactional
    public void delete(Long id) {
        Medecin medecin = requireMedecin(id);
        if (creneauRepository.existsByMedecinId(id)) {
            throw new BusinessRuleException("Supprimez d'abord les créneaux du médecin.");
        }
        medecinRepository.delete(medecin);
    }

    public Medecin requireMedecin(Long id) {
        return medecinRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Médecin introuvable : " + id));
    }

    public static MedecinResponse toResponse(Medecin medecin) {
        return new MedecinResponse(medecin.getId(), medecin.getUserId(), medecin.getNom(),
                medecin.getSpecialite(), medecin.getVille());
    }
}
