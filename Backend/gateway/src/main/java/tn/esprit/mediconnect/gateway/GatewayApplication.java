package tn.esprit.mediconnect.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
@EnableDiscoveryClient
public class GatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }

    /**
     * Routes de la Gateway definies en Java (RouteLocator).
     * lb://<nom> : le service est retrouve dans Eureka et la charge est repartie (Round Robin).
     */
    @Bean
    public RouteLocator routes(RouteLocatorBuilder builder) {
        return builder.routes()

                // ---- Routes metier ----
                .route("ms1-medicaments", r -> r
                        .path("/api/medications/**", "/api/pharmacies/**", "/api/reservations/**", "/api/stocks/**")
                        .uri("lb://ms1-medicaments"))

                .route("ms2-analyses", r -> r
                        .path("/api/labs/**", "/api/lab-requests/**", "/api/analyses/**")
                        .uri("lb://ms2-analyses"))

                .route("ms3-rendez-vous", r -> r
                        .path("/api/appointments/**", "/api/doctors/**", "/api/slots/**")
                        .uri("lb://ms3-rendez-vous"))

                .route("ms4-traitements", r -> r
                        .path("/api/treatments/**", "/api/prescriptions/**", "/api/intakes/**", "/api/reminders/**")
                        .uri("lb://ms4-traitements"))

                .route("ms5-gardes", r -> r
                        .path("/api/on-call/**", "/api/zones/**", "/api/emergency-services/**")
                        .uri("lb://ms5-gardes"))

                .route("ms6-hospitalisation", r -> r
                        .path("/api/admissions/**", "/api/rooms/**")
                        .uri("lb://ms6-hospitalisation"))
                .route("ms7-prediction", r -> r
                        .path("/api/forecast/**", "/api/recommendations/**", "/api/models/**", "/api/demo/**")
                        .uri("lb://ms7-prediction"))

                // ---- Routes de documentation (Swagger unifie) ----
                // /ms4-traitements/v3/api-docs -> StripPrefix(1) -> /v3/api-docs sur ms4-traitements
                .route("ms1-docs", r -> r.path("/ms1-medicaments/v3/api-docs")
                        .filters(f -> f.stripPrefix(1)).uri("lb://ms1-medicaments"))
                .route("ms2-docs", r -> r.path("/ms2-analyses/v3/api-docs")
                        .filters(f -> f.stripPrefix(1)).uri("lb://ms2-analyses"))
                .route("ms3-docs", r -> r.path("/ms3-rendez-vous/v3/api-docs")
                        .filters(f -> f.stripPrefix(1)).uri("lb://ms3-rendez-vous"))
                .route("ms4-docs", r -> r.path("/ms4-traitements/v3/api-docs")
                        .filters(f -> f.stripPrefix(1)).uri("lb://ms4-traitements"))
                .route("ms5-docs", r -> r.path("/ms5-gardes/v3/api-docs")
                        .filters(f -> f.stripPrefix(1)).uri("lb://ms5-gardes"))
                .route("ms6-docs", r -> r.path("/ms6-hospitalisation/v3/api-docs")
                        .filters(f -> f.stripPrefix(1)).uri("lb://ms6-hospitalisation"))
                .route("ms7-docs", r -> r.path("/ms7-prediction/v3/api-docs")
                        .filters(f -> f.stripPrefix(1)).uri("lb://ms7-prediction"))

                .build();
    }
}
