package tn.esprit.hospitalisation.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI ms6OpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("MS6 Hospitalisation")
                        .description("Admissions, séjours, chambres et sorties")
                        .version("1.0"))
                .servers(List.of(new Server().url("/")));
    }
}
