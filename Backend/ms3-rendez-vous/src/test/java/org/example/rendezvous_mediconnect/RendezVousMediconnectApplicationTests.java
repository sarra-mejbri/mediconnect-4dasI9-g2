package org.example.rendezvous_mediconnect;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.rendezvous_mediconnect.api.CreneauController;
import org.example.rendezvous_mediconnect.api.MedecinController;
import org.example.rendezvous_mediconnect.api.RendezVousController;
import org.example.rendezvous_mediconnect.service.CreneauService;
import org.example.rendezvous_mediconnect.service.MedecinService;
import org.example.rendezvous_mediconnect.service.RendezVousService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class RendezVousMediconnectApplicationTests {
    private MedecinService medecinService;
    private CreneauService creneauService;
    private RendezVousService rendezVousService;
    private MockMvc medecinMvc;
    private MockMvc creneauMvc;
    private MockMvc rendezVousMvc;

    @BeforeEach
    void setUp() {
        medecinService = mock(MedecinService.class);
        creneauService = mock(CreneauService.class);
        rendezVousService = mock(RendezVousService.class);
        MappingJackson2HttpMessageConverter json = new MappingJackson2HttpMessageConverter(
                new ObjectMapper().findAndRegisterModules());

        medecinMvc = standaloneSetup(new MedecinController(medecinService, creneauService))
                .setMessageConverters(json).build();
        creneauMvc = standaloneSetup(new CreneauController(creneauService))
                .setMessageConverters(json).build();
        rendezVousMvc = standaloneSetup(new RendezVousController(rendezVousService))
                .setMessageConverters(json).build();
    }

    @Test
    void doctorAndSlotMethodsReturn200WithoutToken() throws Exception {
        medecinMvc.perform(get("/api/doctors")).andExpect(status().isOk());
        medecinMvc.perform(get("/api/doctors/1")).andExpect(status().isOk());
        medecinMvc.perform(post("/api/doctors").contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":\"doctor-demo\",\"nom\":\"Dr Demo\",\"specialite\":\"Cardiologie\",\"ville\":\"Tunis\"}"))
                .andExpect(status().isOk());
        medecinMvc.perform(put("/api/doctors/1").contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":\"doctor-demo\",\"nom\":\"Dr Demo\",\"specialite\":\"Cardiologie\",\"ville\":\"Tunis\"}"))
                .andExpect(status().isOk());
        medecinMvc.perform(delete("/api/doctors/1")).andExpect(status().isOk());
        medecinMvc.perform(get("/api/doctors/1/slots")).andExpect(status().isOk());
        medecinMvc.perform(post("/api/doctors/1/slots").contentType(MediaType.APPLICATION_JSON)
                .content("{\"debut\":\"2030-01-01T09:00:00\",\"fin\":\"2030-01-01T09:30:00\"}"))
                .andExpect(status().isOk());

        creneauMvc.perform(post("/api/slots?doctorId=1").contentType(MediaType.APPLICATION_JSON)
                .content("{\"debut\":\"2030-01-01T11:00:00\",\"fin\":\"2030-01-01T11:30:00\"}"))
                .andExpect(status().isOk());
        creneauMvc.perform(get("/api/slots/1")).andExpect(status().isOk());
        creneauMvc.perform(put("/api/slots/1").contentType(MediaType.APPLICATION_JSON)
                .content("{\"debut\":\"2030-01-01T10:00:00\",\"fin\":\"2030-01-01T10:30:00\"}"))
                .andExpect(status().isOk());
        creneauMvc.perform(delete("/api/slots/1")).andExpect(status().isOk());
    }

    @Test
    void appointmentMethodsReturn200WithoutToken() throws Exception {
        rendezVousMvc.perform(get("/api/appointments")).andExpect(status().isOk());
        rendezVousMvc.perform(get("/api/appointments/1")).andExpect(status().isOk());
        rendezVousMvc.perform(post("/api/appointments").contentType(MediaType.APPLICATION_JSON)
                .content("{\"creneauId\":1,\"patientId\":\"patient-demo\",\"motif\":\"Consultation\"}"))
                .andExpect(status().isOk());
        rendezVousMvc.perform(put("/api/appointments/1").contentType(MediaType.APPLICATION_JSON)
                .content("{\"motif\":\"Motif modifié\"}"))
                .andExpect(status().isOk());
        rendezVousMvc.perform(delete("/api/appointments/1")).andExpect(status().isOk());
        rendezVousMvc.perform(patch("/api/appointments/1/status").contentType(MediaType.APPLICATION_JSON)
                .content("{\"statut\":\"CONFIRME\"}"))
                .andExpect(status().isOk());
        rendezVousMvc.perform(patch("/api/appointments/1/cancel")).andExpect(status().isOk());
    }
}
