package com.mediconnect.ms2.service;

import com.mediconnect.ms2.client.HospitalisationClient;
import com.mediconnect.ms2.dto.AdmissionDTO;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Interroge MS6 sans jamais bloquer la demande d'analyse (Resilience4j, instance "ms6") :
 * - timeout : delais OpenFeign ;
 * - retry : un deuxieme essai si l'appel echoue ;
 * - circuit breaker : apres trop d'echecs le circuit s'ouvre, MS6 n'est plus appele pendant 20 s ;
 * - repli : patient considere comme non hospitalise, donc priorite normale.
 * Etat du circuit : http://localhost:8082/actuator/circuitbreakers
 */
@Service
public class HospitalisationService {

    public static final String MS6 = "ms6";

    private static final Logger log = LoggerFactory.getLogger(HospitalisationService.class);

    private final HospitalisationClient client;

    public HospitalisationService(HospitalisationClient client) {
        this.client = client;
    }

    /**
     * Liste d'admissions EN_COURS non vide = patient hospitalise.
     * Le retry entoure le circuit breaker : le repli est donc place sur @Retry (sinon il n'y aurait jamais de 2e essai).
     */
    @Retry(name = MS6, fallbackMethod = "repli")
    @CircuitBreaker(name = MS6)
    public boolean estHospitalise(String patientId) {
        List<AdmissionDTO> admissions = client.chercherAdmissions(patientId, "EN_COURS");
        return admissions != null && !admissions.isEmpty();
    }

    /** Meme signature que estHospitalise + l'erreur (MS6 arrete, trop lent, ou circuit ouvert). */
    private boolean repli(String patientId, Throwable erreur) {
        log.warn("MS6 indisponible, priorite normale pour le patient {} : {}", patientId, erreur.toString());
        return false;
    }
}
