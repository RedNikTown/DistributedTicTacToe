package org.example.engine;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for the Game Engine Service.
 *
 * <p>The engine owns the authoritative Tic Tac Toe rules: it stores board state,
 * validates moves and reports the outcome after every move. It is intentionally
 * unaware of "sessions" or automation - that orchestration lives in the
 * Game Session Service.
 */
@SpringBootApplication
public class GameEngineApplication {

    public static void main(String[] args) {
        SpringApplication.run(GameEngineApplication.class, args);
    }
}
