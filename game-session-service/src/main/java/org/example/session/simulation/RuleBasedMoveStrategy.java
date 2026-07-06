package org.example.session.simulation;

import org.example.session.model.Symbol;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A light "rule-based with randomness" strategy that makes the automated match
 * look purposeful without being unbeatable:
 * <ol>
 *   <li>take an immediately winning cell, if one exists;</li>
 *   <li>otherwise block the opponent's immediate win;</li>
 *   <li>otherwise take the center;</li>
 *   <li>otherwise play a random remaining cell (favouring corners).</li>
 * </ol>
 *
 * <p>The remaining randomness keeps successive games from being identical, which
 * is nice for a demo. A seeded constructor is provided for deterministic tests.
 */
@Component
public class RuleBasedMoveStrategy implements MoveStrategy {

    private static final int CENTER = 4;
    private static final int[] CORNERS = {0, 2, 6, 8};

    private static final int[][] WINNING_LINES = {
            {0, 1, 2}, {3, 4, 5}, {6, 7, 8},
            {0, 3, 6}, {1, 4, 7}, {2, 5, 8},
            {0, 4, 8}, {2, 4, 6}
    };

    private final Random random;

    public RuleBasedMoveStrategy() {
        this(new Random());
    }

    /** For deterministic unit tests. */
    public RuleBasedMoveStrategy(Random random) {
        this.random = random;
    }

    @Override
    public int chooseMove(List<String> board, Symbol symbol) {
        List<Integer> empties = emptyCells(board);
        if (empties.isEmpty()) {
            throw new IllegalStateException("No empty cell available to move into");
        }

        // 1. Win if we can.
        int winning = findCompletingCell(board, symbol.name(), empties);
        if (winning >= 0) {
            return winning;
        }

        // 2. Block the opponent's win.
        int blocking = findCompletingCell(board, symbol.opponent().name(), empties);
        if (blocking >= 0) {
            return blocking;
        }

        // 3. Take the center.
        if (empties.contains(CENTER)) {
            return CENTER;
        }

        // 4. Prefer a random free corner, else any free cell.
        List<Integer> freeCorners = new ArrayList<>();
        for (int corner : CORNERS) {
            if (empties.contains(corner)) {
                freeCorners.add(corner);
            }
        }
        List<Integer> pool = freeCorners.isEmpty() ? empties : freeCorners;
        return pool.get(random.nextInt(pool.size()));
    }

    /** @return an empty cell that would complete a line for {@code mark}, or -1. */
    private int findCompletingCell(List<String> board, String mark, List<Integer> empties) {
        for (int[] line : WINNING_LINES) {
            int markCount = 0;
            int emptyCell = -1;
            for (int cell : line) {
                String value = board.get(cell);
                if (mark.equals(value)) {
                    markCount++;
                } else if (value.isEmpty()) {
                    emptyCell = cell;
                } else {
                    emptyCell = -2; // line blocked by the other mark
                }
            }
            if (markCount == 2 && emptyCell >= 0 && empties.contains(emptyCell)) {
                return emptyCell;
            }
        }
        return -1;
    }

    private List<Integer> emptyCells(List<String> board) {
        List<Integer> empties = new ArrayList<>();
        for (int i = 0; i < board.size(); i++) {
            if (board.get(i).isEmpty()) {
                empties.add(i);
            }
        }
        return empties;
    }
}
