package org.example.engine.exception;

/**
 * Thrown when a game id is unknown to the engine. Surfaces as HTTP 404 Not Found.
 */
public class GameNotFoundException extends RuntimeException {
    public GameNotFoundException(String gameId) {
        super("Game not found: " + gameId);
    }
}
