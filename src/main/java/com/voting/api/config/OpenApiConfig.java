package com.voting.api.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI votingOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Voting System API")
                        .version("1.0.0")
                        .description("RESTful API for managing voters, candidates, single-vote enforcement, and election statistics."));
    }
}
