package tn.esprit.hospitalisation.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.hospitalisation.client.RendezVousClient;
import tn.esprit.hospitalisation.dto.RendezVousDTO;
import tn.esprit.hospitalisation.dto.RendezVousRequest;
import tn.esprit.hospitalisation.entity.Sortie;

/** Rendez-vous de suivi apres une sortie (appel synchrone a MS3). */
@Service
@RequiredArgsConstructor
public class RendezVousSuiviService {

    private final RendezVousClient client;
    private final SortieService sortieService;

    /**
     * Reserve le creneau dans MS3. Sans creneau, ou si MS3 est arrete ou refuse,
     * la sortie reste enregistree et le rendez-vous reste A_PLANIFIER.
     */
    public Sortie planifier(Sortie sortie, Long creneauId) {
        if (creneauId == null || sortie.getRendezVousId() != null) return sortie;
        RendezVousDTO rdv;
        try {
            rdv = client.reserver(new RendezVousRequest(
                    sortie.getAdmission().getPatientId(), creneauId, "Suivi après hospitalisation"));
        } catch (Exception e) {
            System.out.println("Rendez-vous de suivi non reserve dans MS3 (a planifier) : " + e.getMessage());
            return sortie;
        }
        if (rdv == null || rdv.id() == null) return sortie;
        return sortieService.enregistrerRendezVous(sortie.getAdmissionId(), rdv.id());
    }
}
