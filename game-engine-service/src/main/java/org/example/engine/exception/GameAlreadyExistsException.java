package org.example.engine.exception;

/**
 * Thrown when attempting to create a game with an id that already exists.
 * Surfaces as HTTP 409 Conflict.
 */
public class GameAlreadyExistsException extends RuntimeException {
    public GameAlreadyExistsException(String gameId) {
        super("Game already exists: " + gameId);
    }
}
