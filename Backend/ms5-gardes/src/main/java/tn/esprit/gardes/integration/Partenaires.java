package tn.esprit.gardes.integration;

import feign.FeignException;
import feign.RequestInterceptor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class Partenaires {
    private final Pharmacies pharmacies;
    private final Chambres chambres;

    public record Pharmacie(Long id, String nom, String adresse, String ville, String telephone) {}
    public record Chambre(Long id, String numero, String service, String type) {}

    @FeignClient(name = "ms1-medicaments", configuration = Jeton.class)
    public interface Pharmacies {
        @GetMapping("/api/pharmacies/get/{id}")
        Pharmacie trouver(@PathVariable("id") Long id);
    }

    @FeignClient(name = "ms6-hospitalisation", configuration = Jeton.class)
    public interface Chambres {
        @GetMapping("/api/rooms/available")
        List<Chambre> disponibles();
    }

    public static class Jeton {
        @Bean
        RequestInterceptor transmettre() {
            return template -> {
                if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
                    String token = attributes.getRequest().getHeader(HttpHeaders.AUTHORIZATION);
                    if (token != null) {
                        template.header(HttpHeaders.AUTHORIZATION, token);
                    }
                }
            };
        }
    }

    public Pharmacie pharmacie(Long id) {
        try {
            Pharmacie resultat = pharmacies.trouver(id);
            if (resultat != null) {
                return resultat;
            }
        } catch (FeignException ex) {
            log.warn("MS1 indisponible pour la pharmacie {} (statut {})", id, ex.status());
        }
        return new Pharmacie(id, "indisponible", null, null, null);
    }

    public Integer chambresDisponibles() {
        try {
            List<Chambre> disponibles = chambres.disponibles();
            return disponibles == null ? null : disponibles.size();
        } catch (FeignException ex) {
            log.warn("Disponibilité MS6 inconnue (statut {})", ex.status());
            return null;
        }
    }
}
