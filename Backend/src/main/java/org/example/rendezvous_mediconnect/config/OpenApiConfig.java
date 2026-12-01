package org.example.rendezvous_mediconnect.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
@OpenAPIDefinition(info = @Info(title = "MediConnect - Rendez-vous médicaux", version = "1.0"))
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {

    /**
     * Keeps Swagger's Try it out requests on the origin that served the UI.
     * This lets the direct UI call port 8083 and the Gateway UI call port 8085.
     */
    @Bean
    OpenApiCustomizer currentOriginServer() {
        return openApi -> openApi.setServers(List.of(
                new Server().url("/").description("Hôte courant (API ou Gateway)")));
    }
}
