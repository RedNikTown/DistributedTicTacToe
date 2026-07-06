package org.example.session;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Entry point for the Game Session Service.
 *
 * <p>This service creates game sessions, drives an automated match by generating
 * moves for both players and forwarding them to the Game Engine Service, and
 * streams live progress to the browser UI over Server-Sent Events. It also serves
 * the static UI from {@code src/main/resources/static}.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
@EnableAsync
public class GameSessionApplication {

    public static void main(String[] args) {
        SpringApplication.run(GameSessionApplication.class, args);
    }
}
