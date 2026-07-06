package org.example.session.sse;

import org.example.session.dto.SessionResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Fan-out hub for Server-Sent Events. The UI opens one SSE stream per session;
 * the simulation publishes a "state" event after every move and a final
 * "completed" event, letting the board update live in the browser.
 */
@Component
public class SessionEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(SessionEventPublisher.class);
    /** Keep streams open well beyond the length of a game. */
    private static final long SSE_TIMEOUT_MS = 5 * 60 * 1000L;

    private final Map<String, List<SseEmitter>> emittersBySession = new ConcurrentHashMap<>();

    /**
     * Register a new SSE stream for a session. The optional {@code initialState}
     * is delivered immediately so a subscriber that connects late still renders
     * the current board.
     */
    public SseEmitter subscribe(String sessionId, SessionResponse initialState) {
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);
        List<SseEmitter> emitters =
                emittersBySession.computeIfAbsent(sessionId, key -> new CopyOnWriteArrayList<>());
        emitters.add(emitter);

        emitter.onCompletion(() -> remove(sessionId, emitter));
        emitter.onTimeout(() -> remove(sessionId, emitter));
        emitter.onError(throwable -> remove(sessionId, emitter));

        if (initialState != null) {
            sendTo(emitter, sessionId, "state", initialState);
        }
        return emitter;
    }

    /** Push the latest session state to every subscriber of the session. */
    public void publishState(String sessionId, SessionResponse state) {
        send(sessionId, "state", state);
    }

    /** Push a final state and close the streams for the session. */
    public void publishCompleted(String sessionId, SessionResponse state) {
        send(sessionId, "completed", state);
        closeStreams(sessionId);
    }

    /** Notify subscribers that the simulation failed, then close the streams. */
    public void publishError(String sessionId, String message) {
        List<SseEmitter> emitters = emittersBySession.get(sessionId);
        if (emitters != null) {
            for (SseEmitter emitter : emitters) {
                try {
                    // Named "failed" (not "error") so it does not collide with the
                    // browser EventSource's built-in transport "error" event.
                    emitter.send(SseEmitter.event().name("failed").data(new ErrorEvent(message)));
                } catch (IOException | IllegalStateException ex) {
                    log.debug("Dropping SSE emitter for session {}: {}", sessionId, ex.getMessage());
                }
            }
        }
        closeStreams(sessionId);
    }

    private void closeStreams(String sessionId) {
        List<SseEmitter> emitters = emittersBySession.remove(sessionId);
        if (emitters != null) {
            emitters.forEach(SseEmitter::complete);
        }
    }

    /** Payload for the "error" SSE event. */
    public record ErrorEvent(String message) {
    }

    private void send(String sessionId, String eventName, SessionResponse state) {
        List<SseEmitter> emitters = emittersBySession.get(sessionId);
        if (emitters == null) {
            return;
        }
        for (SseEmitter emitter : emitters) {
            sendTo(emitter, sessionId, eventName, state);
        }
    }

    private void sendTo(SseEmitter emitter, String sessionId, String eventName, SessionResponse state) {
        try {
            emitter.send(SseEmitter.event().name(eventName).data(state));
        } catch (IOException | IllegalStateException ex) {
            // Client went away or emitter already completed - drop it quietly.
            log.debug("Dropping SSE emitter for session {}: {}", sessionId, ex.getMessage());
            remove(sessionId, emitter);
        }
    }

    private void remove(String sessionId, SseEmitter emitter) {
        List<SseEmitter> emitters = emittersBySession.get(sessionId);
        if (emitters != null) {
            emitters.remove(emitter);
        }
    }
}
