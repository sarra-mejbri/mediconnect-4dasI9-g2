package com.mediconnect.medicaments.service;

import com.mediconnect.medicaments.client.PrevisionClient;
import com.mediconnect.medicaments.dto.DisponibiliteDTO;
import com.mediconnect.medicaments.dto.PrevisionDTO;
import com.mediconnect.medicaments.entity.Medicament;
import com.mediconnect.medicaments.entity.Stock;
import com.mediconnect.medicaments.repository.MedicamentRepository;
import com.mediconnect.medicaments.repository.StockRepository;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** Disponibilite d'un medicament par pharmacie, completee par la prevision de MS7 (appel synchrone) */
@Service
@AllArgsConstructor
public class DisponibiliteService {

    MedicamentRepository medicamentRepository;
    StockRepository stockRepository;
    PrevisionClient previsionClient;

    public DisponibiliteDTO getDisponibilite(Long medicamentId) {
        Medicament medicament = medicamentRepository.findById(medicamentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Médicament introuvable"));
        List<PrevisionDTO> previsions = getPrevisions(medicamentId);
        List<DisponibiliteDTO.Ligne> lignes = stockRepository.findByMedicamentId(medicamentId).stream()
                .filter(stock -> stock.getPharmacie() != null)
                .map(stock -> versLigne(stock, previsions))
                .toList();
        return new DisponibiliteDTO(medicament, lignes);
    }

    /** Repli : MS7 arrete ou sans donnees (404) -> fiche affichee sans prevision */
    private List<PrevisionDTO> getPrevisions(Long medicamentId) {
        try {
            List<PrevisionDTO> previsions = previsionClient.getPrevisions(medicamentId);
            return previsions != null ? previsions : List.of();
        } catch (Exception e) {
            System.out.println("Pas de prevision de MS7 pour le medicament " + medicamentId + " : " + e.getMessage());
            return List.of();
        }
    }

    private DisponibiliteDTO.Ligne versLigne(Stock stock, List<PrevisionDTO> previsions) {
        PrevisionDTO prevision = previsions.stream()
                .filter(p -> stock.getPharmacie().getId().equals(p.pharmacieId()))
                .findFirst().orElse(null);
        return new DisponibiliteDTO.Ligne(stock.getId(), stock.getPharmacie(), stock.getQuantite(), stock.getSeuilAlerte(),
                prevision != null ? prevision.demandePrevue() : null,
                prevision != null ? prevision.risqueRupture() : null);
    }
}
