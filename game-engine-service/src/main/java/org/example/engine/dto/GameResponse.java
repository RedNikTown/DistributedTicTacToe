package org.example.engine.dto;

import org.example.engine.model.Game;
import org.example.engine.model.GameStatus;
import org.example.engine.model.Symbol;

import java.util.List;

/**
 * API view of a game's state.
 *
 * @param gameId    the game id
 * @param status    one of IN_PROGRESS, X_WON, O_WON, DRAW
 * @param winner    the winning symbol, or {@code null} for a draw / unfinished game
 * @param nextTurn  the symbol due to move next, or {@code null} once finished
 * @param board     9 cells, each "X", "O" or "" (empty)
 * @param moveCount number of moves played so far
 */
public record GameResponse(
        String gameId,
        GameStatus status,
        Symbol winner,
        Symbol nextTurn,
        List<String> board,
        int moveCount
) {
    public static GameResponse from(Game game) {
        return new GameResponse(
                game.getId(),
                game.getStatus(),
                game.getWinner(),
                game.getNextTurn(),
                game.getBoard(),
                game.getMoveCount()
        );
    }
}
