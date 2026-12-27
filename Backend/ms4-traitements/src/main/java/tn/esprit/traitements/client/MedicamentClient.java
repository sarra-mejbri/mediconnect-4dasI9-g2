package tn.esprit.traitements.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.esprit.traitements.dto.MedicamentDTO;

/**
 * Communication synchrone MS4 -> MS1 (OpenFeign).
 * name = nom de MS1 dans Eureka : l'adresse (host:port) est retrouvee dans Eureka.
 */
@FeignClient(name = "ms1-medicaments")
public interface MedicamentClient {

    @GetMapping("/api/medications/get/{id}")
    MedicamentDTO findById(@PathVariable("id") Long id);
}
