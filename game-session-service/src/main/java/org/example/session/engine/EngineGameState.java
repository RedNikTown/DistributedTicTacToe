package org.example.session.engine;

import org.example.session.model.GameStatus;
import org.example.session.model.Symbol;

import java.util.List;

/**
 * The engine's view of a game, as returned by the Game Engine Service REST API.
 * Field names and enum values match the engine's {@code GameResponse}.
 */
public record EngineGameState(
        String gameId,
        GameStatus status,
        Symbol winner,
        Symbol nextTurn,
        List<String> board,
        int moveCount
) {
}
