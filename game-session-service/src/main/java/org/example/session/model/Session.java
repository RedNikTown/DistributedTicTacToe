package org.example.session.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * A game session: the session-service's record of one automated match.
 *
 * <p>Mirrors the authoritative game state held by the engine (board, status,
 * whose turn it is) and additionally keeps the local move history and the
 * simulation lifecycle. All mutating and reading methods are {@code synchronized}
 * so a simulation thread and concurrent HTTP reads see a consistent snapshot.
 */
public class Session {

    /** Guards against a session being simulated more than once concurrently. */
    public enum SimulationState {
        NOT_STARTED,
        RUNNING,
        COMPLETED
    }

    private final String sessionId;
    /** The engine game id. Kept equal to the session id for simplicity. */
    private final String gameId;
    private final Instant createdAt = Instant.now();
    private final List<MoveRecord> moves = new ArrayList<>();

    private GameStatus status = GameStatus.IN_PROGRESS;
    private List<String> board = List.of("", "", "", "", "", "", "", "", "");
    private Symbol winner;
    private Symbol nextTurn = Symbol.X;
    private SimulationState simulationState = SimulationState.NOT_STARTED;

    public Session(String sessionId) {
        this.sessionId = sessionId;
        this.gameId = sessionId;
    }

    /** Replace the mirrored game state with the latest snapshot from the engine. */
    public synchronized void updateGameState(GameStatus status, List<String> board,
                                             Symbol winner, Symbol nextTurn) {
        this.status = status;
        this.board = List.copyOf(board);
        this.winner = winner;
        this.nextTurn = nextTurn;
    }

    public synchronized void addMove(MoveRecord move) {
        moves.add(move);
    }

    /**
     * Atomically transition to {@link SimulationState#RUNNING}.
     *
     * @return {@code true} if this call started the simulation, {@code false} if a
     * simulation is already running or has already completed.
     */
    public synchronized boolean tryStartSimulation() {
        if (simulationState == SimulationState.NOT_STARTED) {
            simulationState = SimulationState.RUNNING;
            return true;
        }
        return false;
    }

    public synchronized void markSimulationCompleted() {
        this.simulationState = SimulationState.COMPLETED;
    }

    public synchronized SimulationState getSimulationState() {
        return simulationState;
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getGameId() {
        return gameId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public synchronized GameStatus getStatus() {
        return status;
    }

    public synchronized List<String> getBoard() {
        return board;
    }

    public synchronized Symbol getWinner() {
        return winner;
    }

    public synchronized Symbol getNextTurn() {
        return nextTurn;
    }

    /** @return an immutable copy of the move history in play order. */
    public synchronized List<MoveRecord> getMoves() {
        return List.copyOf(moves);
    }
}
