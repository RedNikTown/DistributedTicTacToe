package org.example.session.dto;

import org.example.session.model.GameStatus;
import org.example.session.model.MoveRecord;
import org.example.session.model.Session;
import org.example.session.model.Symbol;

import java.time.Instant;
import java.util.List;

/**
 * API view of a session: the mirrored game state plus the local move history.
 *
 * @param sessionId       the session id (also the engine game id)
 * @param gameId          the engine game id
 * @param status          IN_PROGRESS, X_WON, O_WON or DRAW
 * @param winner          winning symbol, or {@code null} for draw / unfinished
 * @param nextTurn        symbol due to move next, or {@code null} once finished
 * @param board           9 cells, each "X", "O" or "" (empty)
 * @param moves           move history in play order
 * @param simulationState NOT_STARTED, RUNNING or COMPLETED
 * @param createdAt       when the session was created
 */
public record SessionResponse(
        String sessionId,
        String gameId,
        GameStatus status,
        Symbol winner,
        Symbol nextTurn,
        List<String> board,
        List<MoveRecord> moves,
        Session.SimulationState simulationState,
        Instant createdAt
) {
    public static SessionResponse from(Session session) {
        return new SessionResponse(
                session.getSessionId(),
                session.getGameId(),
                session.getStatus(),
                session.getWinner(),
                session.getNextTurn(),
                session.getBoard(),
                session.getMoves(),
                session.getSimulationState(),
                session.getCreatedAt()
        );
    }
}
