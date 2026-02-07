package com.example.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.info.License;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPIConfiguration - Swagger/OpenAPI 3.0 Configuration
 * 
 * Enables comprehensive API documentation with:
 * - Full endpoint documentation
 * - Request/response schemas
 * - Error response examples
 * - Security scheme definitions (extensible)
 * 
 * Access Swagger UI at: http://localhost:8080/swagger-ui.html
 * OpenAPI spec at: http://localhost:8080/v3/api-docs
 */
@Configuration
@OpenAPIDefinition(
    info = @Info(
        title = "AURUM Backend API",
        version = "1.0.0",
        description = "Production-grade Portfolio Manager API for AURUM training project. " +
                      "Implements clean architecture with SOLID principles, " +
                      "featuring comprehensive portfolio management, " +
                      "transaction tracking, and market data integration.",
        contact = @Contact(
            name = "AURUM Development Team",
            email = "dev@aurum.local"
        ),
        license = @License(
            name = "Proprietary",
            url = "https://aurum.local"
        )
    ),
    servers = {
        @Server(
            url = "http://localhost:8080",
            description = "Local Development Server"
        ),
        @Server(
            url = "http://staging.aurum.local",
            description = "Staging Server"
        ),
        @Server(
            url = "https://api.aurum.local",
            description = "Production Server"
        )
    }
)
@SecurityScheme(
    name = "Bearer Authentication",
    type = SecuritySchemeType.HTTP,
    scheme = "bearer",
    bearerFormat = "JWT",
    description = "JWT token for API authentication (future enhancement)",
    in = SecuritySchemeIn.HEADER
)
public class OpenAPIConfiguration {
    // Configuration class for OpenAPI/Swagger integration
    // All annotation-based configuration is handled above
}
