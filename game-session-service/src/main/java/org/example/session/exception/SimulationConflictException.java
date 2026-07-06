package org.example.session.exception;

/**
 * Thrown when a simulation is requested for a session that is already running or
 * has already finished. Surfaces as HTTP 409 Conflict.
 */
public class SimulationConflictException extends RuntimeException {
    public SimulationConflictException(String message) {
        super(message);
    }
}
