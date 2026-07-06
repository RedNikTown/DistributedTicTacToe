package org.example.session.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * Builds the {@link RestClient} used to talk to the Game Engine Service.
 */
@Configuration
public class RestClientConfig {

    @Bean
    public RestClient engineRestClient(RestClient.Builder builder, EngineProperties engineProperties) {
        return builder
                .baseUrl(engineProperties.baseUrl())
                .build();
    }
}
