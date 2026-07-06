package org.example.session.engine;

/**
 * Raised when the session service cannot successfully talk to the engine:
 * the engine is unreachable, times out, or returns an unexpected error.
 * Surfaces to clients as HTTP 502 Bad Gateway.
 */
public class EngineCommunicationException extends RuntimeException {
    public EngineCommunicationException(String message, Throwable cause) {
        super(message, cause);
    }

    public EngineCommunicationException(String message) {
        super(message);
    }
}
