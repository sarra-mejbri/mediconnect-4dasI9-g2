package com.mediconnect.medicaments.client;

import com.mediconnect.medicaments.dto.PrevisionDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * Communication synchrone MS1 -> MS7 (OpenFeign) : prevision de la demande.
 * name = nom de MS7 dans Eureka : l'adresse (host:port) est retrouvee dans Eureka.
 */
@FeignClient(name = "ms7-prediction")
public interface PrevisionClient {

    @GetMapping("/api/forecast/medications")
    List<PrevisionDTO> getPrevisions(@RequestParam("medicamentId") Long medicamentId);
}
