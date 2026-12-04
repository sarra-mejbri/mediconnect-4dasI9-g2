package org.example.rendezvous_mediconnect.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
@OpenAPIDefinition(info = @Info(title = "MediConnect - Rendez-vous médicaux", version = "1.0"))
public class OpenApiConfig {

    /**
     * Keeps Swagger's Try it out requests on the origin that served the UI.
     * This keeps direct and Gateway Swagger requests on the current host and port.
     */
    @Bean
    OpenApiCustomizer currentOriginServer() {
        return openApi -> openApi.setServers(List.of(
                new Server().url("/").description("Hôte courant (API ou Gateway)")));
    }
}
