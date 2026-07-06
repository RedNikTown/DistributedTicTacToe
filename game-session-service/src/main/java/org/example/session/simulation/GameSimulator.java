package org.example.session.simulation;

import org.example.session.config.SimulationProperties;
import org.example.session.model.MoveRecord;
import org.example.session.model.Session;
import org.example.session.model.Symbol;
import org.example.session.engine.EngineClient;
import org.example.session.engine.EngineGameState;
import org.example.session.sse.SessionEventPublisher;
import org.example.session.dto.SessionResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * Runs an automated match to completion.
 *
 * <p>On each turn it asks the {@link MoveStrategy} for a cell for the player whose
 * turn it is (as reported by the engine), forwards the move to the engine, mirrors
 * the returned state back into the {@link Session}, and streams the update to the
 * UI. Runs on a background thread ({@link Async}) so the HTTP request that triggers
 * the simulation returns immediately while the game plays out over SSE.
 */
@Component
public class GameSimulator {

    private static final Logger log = LoggerFactory.getLogger(GameSimulator.class);

    private final EngineClient engineClient;
    private final MoveStrategy moveStrategy;
    private final SessionEventPublisher eventPublisher;
    private final long moveDelayMs;

    public GameSimulator(EngineClient engineClient,
                         MoveStrategy moveStrategy,
                         SessionEventPublisher eventPublisher,
                         SimulationProperties simulationProperties) {
        this.engineClient = engineClient;
        this.moveStrategy = moveStrategy;
        this.eventPublisher = eventPublisher;
        this.moveDelayMs = simulationProperties.moveDelayMs();
    }

    @Async
    public void simulate(Session session) {
        String sessionId = session.getSessionId();
        log.info("Starting simulation for session {}", sessionId);
        try {
            while (!session.getStatus().isTerminal()) {
                Symbol symbol = session.getNextTurn();
                int position = moveStrategy.chooseMove(session.getBoard(), symbol);

                EngineGameState state = engineClient.applyMove(session.getGameId(), symbol, position);
                session.updateGameState(state.status(), state.board(), state.winner(), state.nextTurn());
                session.addMove(new MoveRecord(state.moveCount(), symbol, position));

                eventPublisher.publishState(sessionId, SessionResponse.from(session));
                pauseBetweenMoves();
            }
            session.markSimulationCompleted();
            eventPublisher.publishCompleted(sessionId, SessionResponse.from(session));
            log.info("Simulation for session {} finished with status {}", sessionId, session.getStatus());
        } catch (Exception ex) {
            // A communication failure or unexpected error: stop cleanly and tell the UI.
            log.error("Simulation for session {} failed: {}", sessionId, ex.getMessage(), ex);
            session.markSimulationCompleted();
            eventPublisher.publishError(sessionId, "Simulation failed: " + ex.getMessage());
        }
    }

    private void pauseBetweenMoves() {
        if (moveDelayMs <= 0) {
            return;
        }
        try {
            Thread.sleep(moveDelayMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
