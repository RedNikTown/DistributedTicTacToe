package org.example.session.controller;

import org.example.session.model.Session;
import org.example.session.service.SessionService;
import org.example.session.sse.SessionEventPublisher;
import org.example.session.dto.SessionResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

/**
 * REST API for the Game Session Service.
 */
@RestController
@RequestMapping("/sessions")
public class SessionController {

    private final SessionService sessionService;
    private final SessionEventPublisher eventPublisher;

    public SessionController(SessionService sessionService, SessionEventPublisher eventPublisher) {
        this.sessionService = sessionService;
        this.eventPublisher = eventPublisher;
    }

    /** Create a new session (and its backing game in the engine). */
    @PostMapping
    public ResponseEntity<SessionResponse> createSession(UriComponentsBuilder uriBuilder) {
        Session session = sessionService.createSession();
        URI location = uriBuilder.path("/sessions/{id}").buildAndExpand(session.getSessionId()).toUri();
        return ResponseEntity.created(location).body(SessionResponse.from(session));
    }

    /** Retrieve a session's current game state and move history. */
    @GetMapping("/{sessionId}")
    public SessionResponse getSession(@PathVariable String sessionId) {
        return SessionResponse.from(sessionService.getSession(sessionId));
    }

    /**
     * Trigger the automated simulation. The game plays out on a background thread;
     * follow progress on the SSE stream. Returns 202 Accepted with the current state.
     */
    @PostMapping("/{sessionId}/simulate")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public SessionResponse simulate(@PathVariable String sessionId) {
        return SessionResponse.from(sessionService.simulate(sessionId));
    }

    /** Live stream of session updates as Server-Sent Events. */
    @GetMapping(value = "/{sessionId}/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamEvents(@PathVariable String sessionId) {
        Session session = sessionService.getSession(sessionId); // 404 if unknown
        return eventPublisher.subscribe(sessionId, SessionResponse.from(session));
    }
}
