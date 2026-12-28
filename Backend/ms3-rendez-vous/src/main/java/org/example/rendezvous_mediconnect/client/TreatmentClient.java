package org.example.rendezvous_mediconnect.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "ms4-traitements")
public interface TreatmentClient {

    @GetMapping("/api/treatments")
    List<TreatmentDto> getTreatmentsByPatient(@RequestParam("patientId") String patientId);
}
