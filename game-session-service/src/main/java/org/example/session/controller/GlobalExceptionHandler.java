package org.example.session.controller;

import org.example.session.engine.EngineCommunicationException;
import org.example.session.exception.SessionNotFoundException;
import org.example.session.exception.SimulationConflictException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Maps session-service errors to RFC 7807 {@link ProblemDetail} responses.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(SessionNotFoundException.class)
    public ProblemDetail handleNotFound(SessionNotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, "Session not found", ex.getMessage());
    }

    @ExceptionHandler(SimulationConflictException.class)
    public ProblemDetail handleConflict(SimulationConflictException ex) {
        return problem(HttpStatus.CONFLICT, "Simulation conflict", ex.getMessage());
    }

    @ExceptionHandler(EngineCommunicationException.class)
    public ProblemDetail handleEngineDown(EngineCommunicationException ex) {
        return problem(HttpStatus.BAD_GATEWAY, "Game engine unavailable", ex.getMessage());
    }

    private ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }
}
