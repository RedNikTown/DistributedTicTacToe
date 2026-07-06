package org.example.session.service;

import org.example.session.model.Session;
import org.example.session.engine.EngineGameState;
import org.example.session.engine.EngineClient;
import org.example.session.exception.SessionNotFoundException;
import org.example.session.exception.SimulationConflictException;
import org.example.session.repository.SessionRepository;
import org.example.session.simulation.GameSimulator;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Orchestrates session lifecycle: creating a session (and its backing game in the
 * engine), retrieving it, and kicking off the automated simulation.
 */
@Service
public class SessionService {

    private final EngineClient engineClient;
    private final SessionRepository repository;
    private final GameSimulator simulator;

    public SessionService(EngineClient engineClient,
                          SessionRepository repository,
                          GameSimulator simulator) {
        this.engineClient = engineClient;
        this.repository = repository;
        this.simulator = simulator;
    }

    /**
     * Create a new session and initialize the matching game in the engine.
     *
     * @throws org.example.session.engine.EngineCommunicationException if the engine is unreachable
     */
    public Session createSession() {
        String sessionId = UUID.randomUUID().toString();
        EngineGameState state = engineClient.createGame(sessionId);

        Session session = new Session(state.gameId());
        session.updateGameState(state.status(), state.board(), state.winner(), state.nextTurn());
        repository.save(session);
        return session;
    }

    /** @throws SessionNotFoundException if no session exists for the id */
    public Session getSession(String sessionId) {
        return repository.findById(sessionId)
                .orElseThrow(() -> new SessionNotFoundException(sessionId));
    }

    /**
     * Begin the automated simulation for a session. Runs asynchronously; this call
     * returns as soon as the simulation has been accepted.
     *
     * @throws SessionNotFoundException     if the session does not exist
     * @throws SimulationConflictException  if it is already running or finished
     */
    public Session simulate(String sessionId) {
        Session session = getSession(sessionId);
        if (!session.tryStartSimulation()) {
            throw new SimulationConflictException(
                    "Simulation for session " + sessionId + " is already " + session.getSimulationState());
        }
        simulator.simulate(session);
        return session;
    }
}
