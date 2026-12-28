package tn.esprit.gardes.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.gardes.entity.Garde;
import tn.esprit.gardes.integration.Partenaires;
import tn.esprit.gardes.integration.Partenaires.Pharmacie;
import tn.esprit.gardes.repository.GardeRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class RechercheGardes {

    private final GardeRepository repository;
    private final Partenaires partenaires;

    public record Fiche(Long id, LocalDate date, LocalTime debut, LocalTime fin, Long zoneId,
                        String zone, String ville, Pharmacie pharmacie) {}

    public List<Fiche> parZoneEtDate(String zone, LocalDate date) {
        return fiches(repository.findByZone_NomIgnoreCaseAndDateOrderByHeureDebut(zone, date));
    }

    public List<Fiche> fiches(List<Garde> gardes) {
        Map<Long, Pharmacie> pharmacies = new HashMap<>();
        return gardes.stream().map(garde -> fiche(garde,
                pharmacies.computeIfAbsent(garde.getPharmacieId(), partenaires::pharmacie))).toList();
    }

    public Fiche fiche(Garde garde) {
        return fiche(garde, partenaires.pharmacie(garde.getPharmacieId()));
    }

    private Fiche fiche(Garde garde, Pharmacie pharmacie) {
        var zone = garde.getZone();
        return new Fiche(garde.getId(), garde.getDate(), garde.getHeureDebut(), garde.getHeureFin(),
                zone.getId(), zone.getNom(), zone.getVille(), pharmacie);
    }
}
