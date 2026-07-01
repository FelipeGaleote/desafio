package com.graintransport.scaleweighing.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI scaleWeighingOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Scale Weighing System API")
                .description("Recepcao, estabilizacao e relatorios de weighing de graos")
                .version("0.1.0"));
    }
}
