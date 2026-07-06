package org.example.engine.exception;

/**
 * Thrown when a move cannot be legally applied: the position is out of range,
 * the target cell is already taken, it is not that symbol's turn, or the game
 * has already finished. Surfaces as HTTP 409 Conflict.
 */
public class InvalidMoveException extends RuntimeException {
    public InvalidMoveException(String message) {
        super(message);
    }
}
