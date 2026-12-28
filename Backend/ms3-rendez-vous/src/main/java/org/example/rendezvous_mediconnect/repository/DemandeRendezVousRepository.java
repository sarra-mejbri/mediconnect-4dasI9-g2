package org.example.rendezvous_mediconnect.repository;

import org.example.rendezvous_mediconnect.domain.DemandeRendezVous;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DemandeRendezVousRepository extends JpaRepository<DemandeRendezVous, Long> {
    boolean existsByEventId(String eventId);
}
