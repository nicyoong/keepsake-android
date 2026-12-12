package com.keepsake.server.api

import io.swagger.v3.oas.models.Components
import io.swagger.v3.oas.models.OpenAPI
import io.swagger.v3.oas.models.info.Info
import io.swagger.v3.oas.models.security.SecurityRequirement
import io.swagger.v3.oas.models.security.SecurityScheme
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

/** The generated contract: bearer JWT, versioned base path, stable error body. */
@Configuration(proxyBeanMethods = false)
class OpenApiConfig {

    @Bean
    fun openApi(): OpenAPI = OpenAPI()
        .info(
            Info()
                .title("Keepsake API")
                .version("v1")
                .description(
                    "Account, document metadata, entity, event and relationship endpoints. " +
                        "The Android app stays offline first and never depends on this API."
                )
        )
        .components(
            Components().addSecuritySchemes(
                "bearerAuth",
                SecurityScheme()
                    .type(SecurityScheme.Type.HTTP)
                    .scheme("bearer")
                    .bearerFormat("JWT")
                    .description("Send the access token from POST /api/v1/auth/login"),
            )
        )
        .addSecurityItem(SecurityRequirement().addList("bearerAuth"))
}
