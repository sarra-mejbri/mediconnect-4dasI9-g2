package tn.esprit.hospitalisation.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import tn.esprit.hospitalisation.dto.RendezVousDTO;
import tn.esprit.hospitalisation.dto.RendezVousRequest;

/**
 * Communication synchrone MS6 -> MS3 (OpenFeign) : rendez-vous de suivi apres une sortie.
 * name = nom de MS3 dans Eureka : l'adresse (host:port) est retrouvee dans Eureka.
 */
@FeignClient(name = "ms3-rendez-vous")
public interface RendezVousClient {

    @PostMapping("/api/appointments")
    RendezVousDTO reserver(@RequestBody RendezVousRequest request);
}
