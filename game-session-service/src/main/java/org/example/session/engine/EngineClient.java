package org.example.session.engine;

import org.example.session.model.Symbol;

/**
 * Abstraction over the Game Engine Service REST API. An interface so the
 * orchestration logic can be unit-tested against a stub engine.
 */
public interface EngineClient {

    /** Create (initialize) a game in the engine using the given id. */
    EngineGameState createGame(String gameId);

    /** Apply a move for {@code symbol} at {@code position} and return the new state. */
    EngineGameState applyMove(String gameId, Symbol symbol, int position);

    /** Fetch the current state of a game. */
    EngineGameState getGame(String gameId);
}
