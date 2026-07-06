package org.example.session.simulation;

import org.example.session.model.Symbol;

import java.util.List;

/**
 * Chooses the next move for an automated player.
 */
public interface MoveStrategy {

    /**
     * Pick a cell to play.
     *
     * @param board  current board as 9 cells, each "X", "O" or "" (empty)
     * @param symbol the symbol that is about to move
     * @return the chosen empty cell index (0..8)
     * @throws IllegalStateException if the board has no empty cell
     */
    int chooseMove(List<String> board, Symbol symbol);
}
