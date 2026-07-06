package org.example.session.simulation;

import org.example.session.model.Symbol;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for {@link RuleBasedMoveStrategy}. A seeded {@link Random} keeps the
 * "otherwise random" branch deterministic.
 */
class RuleBasedMoveStrategyTest {

    private final RuleBasedMoveStrategy strategy = new RuleBasedMoveStrategy(new Random(42));

    @Test
    void takesTheImmediateWin() {
        // X has 0 and 1; playing 2 completes the top row.
        List<String> board = List.of("X", "X", "", "", "O", "", "O", "", "");

        assertThat(strategy.chooseMove(board, Symbol.X)).isEqualTo(2);
    }

    @Test
    void blocksOpponentImmediateWin() {
        // O threatens the top row (0,1); X should block at 2 rather than build elsewhere.
        List<String> board = List.of("O", "O", "", "", "X", "", "", "", "");

        assertThat(strategy.chooseMove(board, Symbol.X)).isEqualTo(2);
    }

    @Test
    void prefersWinOverBlock() {
        // X can win at 2 (row 0) and O could win at 5 (col 2 via 5? no) - construct clearly:
        // X has 0,1 (win at 2); O has 3,6 (win at ... column 0 is 0,3,6 but 0 is X) -> give O 4,7 threatening 1? 1 is X.
        // Simplest: X winning at 2, O winning at 8 via 6,7. X must still take its own win.
        List<String> board = List.of("X", "X", "", "", "", "", "O", "O", "");

        assertThat(strategy.chooseMove(board, Symbol.X)).isEqualTo(2);
    }

    @Test
    void takesCenterOnEmptyBoard() {
        List<String> board = List.of("", "", "", "", "", "", "", "", "");

        assertThat(strategy.chooseMove(board, Symbol.X)).isEqualTo(4);
    }

    @Test
    void takesACornerWhenCenterIsGone() {
        // No win/block available and center taken -> pick a free corner.
        List<String> board = List.of("", "", "", "", "O", "", "", "", "");

        assertThat(strategy.chooseMove(board, Symbol.X)).isIn(0, 2, 6, 8);
    }

    @Test
    void alwaysReturnsAnEmptyCell() {
        List<String> board = List.of("X", "O", "X", "O", "X", "O", "O", "X", "");

        assertThat(strategy.chooseMove(board, Symbol.O)).isEqualTo(8);
    }

    @Test
    void throwsWhenBoardIsFull() {
        List<String> board = List.of("X", "O", "X", "O", "X", "O", "O", "X", "O");

        assertThatThrownBy(() -> strategy.chooseMove(board, Symbol.X))
                .isInstanceOf(IllegalStateException.class);
    }
}
