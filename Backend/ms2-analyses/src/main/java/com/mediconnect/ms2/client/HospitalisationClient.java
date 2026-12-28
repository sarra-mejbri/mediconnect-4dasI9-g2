package com.mediconnect.ms2.client;

import com.mediconnect.ms2.dto.AdmissionDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * Communication synchrone MS2 -> MS6 (OpenFeign) : le patient est-il hospitalise ?
 * name = nom de MS6 dans Eureka : l'adresse (host:port) est retrouvee dans Eureka.
 */
@FeignClient(name = "ms6-hospitalisation")
public interface HospitalisationClient {

    @GetMapping("/api/admissions")
    List<AdmissionDTO> chercherAdmissions(@RequestParam("patientId") String patientId,
                                          @RequestParam("statut") String statut);
}
