package org.example.engine.model;

import org.example.engine.exception.InvalidMoveException;

import java.util.Arrays;
import java.util.List;

/**
 * A single Tic Tac Toe game and the authoritative home of the rules.
 *
 * <p>The board is a flat array of 9 cells indexed 0..8:
 * <pre>
 *   0 | 1 | 2
 *   3 | 4 | 5
 *   6 | 7 | 8
 * </pre>
 *
 * <p>Instances are mutated only through {@link #applyMove(Symbol, int)}, which is
 * {@code synchronized} so that concurrent move requests for the same game are
 * serialized and can never corrupt the board or double-fill a cell.
 */
public class Game {

    private static final int BOARD_SIZE = 9;

    /** All eight winning lines expressed as cell-index triples. */
    private static final int[][] WINNING_LINES = {
            {0, 1, 2}, {3, 4, 5}, {6, 7, 8}, // rows
            {0, 3, 6}, {1, 4, 7}, {2, 5, 8}, // columns
            {0, 4, 8}, {2, 4, 6}             // diagonals
    };

    private final String id;
    private final Symbol[] cells = new Symbol[BOARD_SIZE];
    private GameStatus status = GameStatus.IN_PROGRESS;
    private Symbol nextTurn = Symbol.X; // X always starts
    private int moveCount = 0;

    public Game(String id) {
        this.id = id;
    }

    /**
     * Validate and apply a move, then recompute the game outcome.
     *
     * @param symbol   the player making the move
     * @param position target cell, 0..8
     * @throws InvalidMoveException if the game is over, the position is out of range,
     *                              the cell is occupied, or it is not this symbol's turn
     */
    public synchronized void applyMove(Symbol symbol, int position) {
        if (status.isTerminal()) {
            throw new InvalidMoveException("Game " + id + " is already finished (" + status + ")");
        }
        if (position < 0 || position >= BOARD_SIZE) {
            throw new InvalidMoveException("Position must be between 0 and 8 but was " + position);
        }
        if (symbol != nextTurn) {
            throw new InvalidMoveException("It is " + nextTurn + "'s turn, not " + symbol + "'s");
        }
        if (cells[position] != null) {
            throw new InvalidMoveException("Cell " + position + " is already taken by " + cells[position]);
        }

        cells[position] = symbol;
        moveCount++;
        recomputeStatus(symbol);
    }

    private void recomputeStatus(Symbol lastMoved) {
        if (isWinningFor(lastMoved)) {
            status = GameStatus.wonBy(lastMoved);
        } else if (moveCount == BOARD_SIZE) {
            status = GameStatus.DRAW;
        } else {
            nextTurn = lastMoved.opponent();
        }
    }

    private boolean isWinningFor(Symbol symbol) {
        for (int[] line : WINNING_LINES) {
            if (cells[line[0]] == symbol && cells[line[1]] == symbol && cells[line[2]] == symbol) {
                return true;
            }
        }
        return false;
    }

    public String getId() {
        return id;
    }

    public synchronized GameStatus getStatus() {
        return status;
    }

    /** @return the symbol due to move next, or {@code null} if the game is finished. */
    public synchronized Symbol getNextTurn() {
        return status.isTerminal() ? null : nextTurn;
    }

    /** @return the winning symbol, or {@code null} for a draw or an unfinished game. */
    public synchronized Symbol getWinner() {
        return switch (status) {
            case X_WON -> Symbol.X;
            case O_WON -> Symbol.O;
            default -> null;
        };
    }

    public synchronized int getMoveCount() {
        return moveCount;
    }

    /**
     * @return an immutable snapshot of the board as a list of 9 entries where each
     * cell is {@code "X"}, {@code "O"} or {@code ""} for empty.
     */
    public synchronized List<String> getBoard() {
        return Arrays.stream(cells)
                .map(cell -> cell == null ? "" : cell.name())
                .toList();
    }
}
