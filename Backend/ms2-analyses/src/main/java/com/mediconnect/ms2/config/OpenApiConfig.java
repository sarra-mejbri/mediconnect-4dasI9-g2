package com.mediconnect.ms2.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/** Swagger de MS2. Bouton "Authorize" : coller le token Keycloak pour tester les endpoints securises. */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI ms2OpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("MS2 Analyses")
                        .description("Laboratoires, demandes d'analyse, analyses et résultats")
                        .version("1.0"))
                .servers(List.of(new Server().url("/")))
                .components(new Components().addSecuritySchemes("bearer-jwt",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearer-jwt"));
    }
}
