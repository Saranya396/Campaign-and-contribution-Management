package com.ventureseed.contribution;

import java.util.List;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    OpenAPI openAPI() {
        return new OpenAPI()
                .servers(List.of(new Server().url("/").description("Same host as Swagger UI; use the Gateway for the unified documentation")))
                .info(new Info()
                        .title("VentureSeed Contribution API")
                        .version("1.0.0")
                        .description("Contribution processing and history. Create contribution requires CREATOR or CONTRIBUTOR. Campaign contributor details require owner or ADMIN."))
                .components(new Components().addSecuritySchemes(
                        "bearerAuth",
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Paste the accessToken value from Auth login, without the word Bearer.")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
