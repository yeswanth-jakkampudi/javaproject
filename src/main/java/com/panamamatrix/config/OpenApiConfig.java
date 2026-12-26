package com.panamamatrix.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI 3 / Swagger UI metadata configuration.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI panamaMatrixOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("PanamaMatrix API")
                        .version("0.1.0-week1")
                        .description(
                                "Off-Heap Quantitative Pricing Engine (Java 21 FFM API & Spring Boot). "
                                        + "Initial demonstrator assumes Black-Scholes-Merton European Call/Put pricing "
                                        + "(confirm with mentor)."
                        ));
    }
}
