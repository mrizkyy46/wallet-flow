package com.walletflow.wallet.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.Set;

@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME = "bearerAuth";

    @Bean
    public OpenAPI walletOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("WalletFlow - Wallet Service")
                        .description("""
                                Digital wallet REST API.

                                Features:
                                - User registration and authentication
                                - JWT authorization
                                - Wallet balance inquiry
                                - Wallet top-up
                                - Fund transfer
                                - Transaction idempotency
                                """)
                        .version("1.0.0"))
                .components(new Components()
                        .addSecuritySchemes(
                                SECURITY_SCHEME,
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                        ))
                .addSecurityItem(
                        new SecurityRequirement()
                                .addList(SECURITY_SCHEME)
                );
    }

    @Bean
    public OpenApiCustomizer publicEndpointsCustomizer() {
        return openApi -> {
            if (openApi.getPaths() == null) {
                return;
            }

            Set<String> publicPaths = Set.of(
                    "/api/v1/auth/register",
                    "/api/v1/auth/login",
                    "/actuator/health"
            );

            openApi.getPaths().forEach((path, pathItem) -> {
                if (publicPaths.contains(path)) {
                    pathItem.readOperations().forEach(
                            operation -> operation.setSecurity(List.of())
                    );
                }
            });
        };
    }
}