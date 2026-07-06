package org.example.session.exception;

/**
 * Thrown when a session id is unknown. Surfaces as HTTP 404 Not Found.
 */
public class SessionNotFoundException extends RuntimeException {
    public SessionNotFoundException(String sessionId) {
        super("Session not found: " + sessionId);
    }
}
