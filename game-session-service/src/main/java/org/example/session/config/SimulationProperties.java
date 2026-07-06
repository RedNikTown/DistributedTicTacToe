package org.example.session.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Tuning for automated simulations.
 *
 * @param moveDelayMs pause between moves, in milliseconds. A small delay makes the
 *                    game visibly "play out" in the UI; set to 0 for fast tests.
 */
@ConfigurationProperties(prefix = "session.simulation")
public record SimulationProperties(long moveDelayMs) {
}
