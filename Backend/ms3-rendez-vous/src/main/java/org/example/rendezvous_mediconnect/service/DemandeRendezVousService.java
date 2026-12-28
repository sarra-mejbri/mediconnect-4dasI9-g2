package org.example.rendezvous_mediconnect.service;

import org.example.rendezvous_mediconnect.api.dto.DemandeRendezVousResponse;
import org.example.rendezvous_mediconnect.repository.DemandeRendezVousRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DemandeRendezVousService {
    private final DemandeRendezVousRepository repository;

    public DemandeRendezVousService(DemandeRendezVousRepository repository) {
        this.repository = repository;
    }

    /** Demandes prioritaires encore a traiter, la plus recente en premier */
    @Transactional(readOnly = true)
    public List<DemandeRendezVousResponse> findATraiter() {
        return repository.findByTraiteeFalseOrderByDateDesc().stream()
                .map(d -> new DemandeRendezVousResponse(d.getId(), d.getPatientId(), d.getDemandeAnalyseId(),
                        d.getMotif(), d.isPrioritaire(), d.getDate()))
                .toList();
    }

    @Transactional
    public void marquerTraitee(Long id) {
        repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Demande de rendez-vous introuvable : " + id))
                .marquerTraitee();
    }
}
