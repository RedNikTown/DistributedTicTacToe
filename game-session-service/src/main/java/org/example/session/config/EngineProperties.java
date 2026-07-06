package org.example.session.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration for reaching the Game Engine Service.
 *
 * @param baseUrl base URL of the engine, e.g. {@code http://localhost:8081}
 */
@ConfigurationProperties(prefix = "engine")
public record EngineProperties(String baseUrl) {
}
