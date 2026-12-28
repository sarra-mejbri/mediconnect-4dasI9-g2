package com.mediconnect.ms2.service;

import com.mediconnect.ms2.entity.Analyse;
import com.mediconnect.ms2.entity.DemandeAnalyse;
import com.mediconnect.ms2.entity.Laboratoire;
import com.mediconnect.ms2.enums.Priorite;
import com.mediconnect.ms2.enums.StatutDemande;
import com.mediconnect.ms2.repository.AnalyseRepository;
import com.mediconnect.ms2.repository.DemandeAnalyseRepository;
import com.mediconnect.ms2.repository.LaboratoireRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/** Bilan d'entree cree automatiquement quand MS6 admet un patient en urgence. */
@Service
public class BilanEntreeService {

    private static final Logger log = LoggerFactory.getLogger(BilanEntreeService.class);

    /** L'evenement AdmissionCreee ne contient pas le medecin : la demande est attribuee au service des urgences. */
    public static final String PRESCRIPTEUR = "URGENCES";

    private final DemandeAnalyseRepository demandeRepository;
    private final AnalyseRepository analyseRepository;
    private final LaboratoireRepository laboratoireRepository;

    public BilanEntreeService(DemandeAnalyseRepository demandeRepository,
                              AnalyseRepository analyseRepository,
                              LaboratoireRepository laboratoireRepository) {
        this.demandeRepository = demandeRepository;
        this.analyseRepository = analyseRepository;
        this.laboratoireRepository = laboratoireRepository;
    }

    /** Transaction : la demande et son analyse sont creees ensemble, ou pas du tout (multiplicite 1..*). */
    @Transactional
    public void creer(String eventId, String patientId, LocalDateTime date) {
        // Idempotence : un message recu deux fois ne cree qu'une seule demande
        if (eventId != null && demandeRepository.existsByEventId(eventId)) {
            log.info("Evenement {} deja traite", eventId);
            return;
        }
        // L'evenement ne precise pas le laboratoire : on prend le premier (laboratoire central)
        Laboratoire laboratoire = laboratoireRepository.findFirstByOrderByIdAsc()
                .orElseThrow(() -> new IllegalStateException("aucun laboratoire enregistre"));

        DemandeAnalyse demande = new DemandeAnalyse();
        demande.setEventId(eventId);
        demande.setPatientId(patientId);
        demande.setMedecinId(PRESCRIPTEUR);
        demande.setDatePrelevement(date);
        demande.setPriorite(Priorite.URGENTE);
        demande.setStatut(StatutDemande.EN_ATTENTE);
        demande.setLaboratoire(laboratoire);
        demande = demandeRepository.save(demande);

        Analyse analyse = new Analyse();
        analyse.setType("Bilan d'entree");
        analyse.setDescription("Bilan sanguin demande a l'admission en urgence");
        analyse.setDemande(demande);
        analyseRepository.save(analyse);
        log.info("Bilan d'entree cree (demande {}) pour le patient {}", demande.getId(), patientId);
    }
}
