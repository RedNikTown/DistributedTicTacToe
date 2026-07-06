package org.example.engine.model;

import org.example.engine.exception.InvalidMoveException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for the core Tic Tac Toe rules in {@link Game}.
 */
class GameTest {

    @Test
    void newGameStartsInProgressWithXToMove() {
        Game game = new Game("g1");

        assertThat(game.getStatus()).isEqualTo(GameStatus.IN_PROGRESS);
        assertThat(game.getNextTurn()).isEqualTo(Symbol.X);
        assertThat(game.getWinner()).isNull();
        assertThat(game.getBoard()).containsExactly("", "", "", "", "", "", "", "", "");
    }

    @Test
    void appliesLegalMovesAndAlternatesTurns() {
        Game game = new Game("g1");

        game.applyMove(Symbol.X, 0);
        assertThat(game.getNextTurn()).isEqualTo(Symbol.O);
        assertThat(game.getMoveCount()).isEqualTo(1);

        game.applyMove(Symbol.O, 4);
        assertThat(game.getNextTurn()).isEqualTo(Symbol.X);
        assertThat(game.getBoard().get(0)).isEqualTo("X");
        assertThat(game.getBoard().get(4)).isEqualTo("O");
    }

    @Test
    void detectsRowWin() {
        Game game = new Game("g1");
        game.applyMove(Symbol.X, 0);
        game.applyMove(Symbol.O, 3);
        game.applyMove(Symbol.X, 1);
        game.applyMove(Symbol.O, 4);
        game.applyMove(Symbol.X, 2); // top row X X X

        assertThat(game.getStatus()).isEqualTo(GameStatus.X_WON);
        assertThat(game.getWinner()).isEqualTo(Symbol.X);
        assertThat(game.getNextTurn()).isNull();
    }

    @Test
    void detectsColumnWin() {
        Game game = new Game("g1");
        game.applyMove(Symbol.X, 0);
        game.applyMove(Symbol.O, 1);
        game.applyMove(Symbol.X, 3);
        game.applyMove(Symbol.O, 2);
        game.applyMove(Symbol.X, 6); // left column X X X

        assertThat(game.getStatus()).isEqualTo(GameStatus.X_WON);
    }

    @Test
    void detectsDiagonalWinForO() {
        Game game = new Game("g1");
        game.applyMove(Symbol.X, 1);
        game.applyMove(Symbol.O, 0);
        game.applyMove(Symbol.X, 2);
        game.applyMove(Symbol.O, 4);
        game.applyMove(Symbol.X, 5);
        game.applyMove(Symbol.O, 8); // diagonal 0-4-8 for O

        assertThat(game.getStatus()).isEqualTo(GameStatus.O_WON);
        assertThat(game.getWinner()).isEqualTo(Symbol.O);
    }

    @Test
    void detectsDraw() {
        Game game = new Game("g1");
        // X O X
        // X O O
        // O X X  -> full board, no winner
        game.applyMove(Symbol.X, 0);
        game.applyMove(Symbol.O, 1);
        game.applyMove(Symbol.X, 2);
        game.applyMove(Symbol.O, 4);
        game.applyMove(Symbol.X, 3);
        game.applyMove(Symbol.O, 5);
        game.applyMove(Symbol.X, 7);
        game.applyMove(Symbol.O, 6);
        game.applyMove(Symbol.X, 8);

        assertThat(game.getStatus()).isEqualTo(GameStatus.DRAW);
        assertThat(game.getWinner()).isNull();
        assertThat(game.getNextTurn()).isNull();
        assertThat(game.getMoveCount()).isEqualTo(9);
    }

    @Test
    void rejectsMoveOnOccupiedCell() {
        Game game = new Game("g1");
        game.applyMove(Symbol.X, 0);

        assertThatThrownBy(() -> game.applyMove(Symbol.O, 0))
                .isInstanceOf(InvalidMoveException.class)
                .hasMessageContaining("already taken");
    }

    @Test
    void rejectsOutOfRangePosition() {
        Game game = new Game("g1");

        assertThatThrownBy(() -> game.applyMove(Symbol.X, 9))
                .isInstanceOf(InvalidMoveException.class)
                .hasMessageContaining("between 0 and 8");
    }

    @Test
    void rejectsMoveWhenNotThePlayersTurn() {
        Game game = new Game("g1");

        assertThatThrownBy(() -> game.applyMove(Symbol.O, 0))
                .isInstanceOf(InvalidMoveException.class)
                .hasMessageContaining("turn");
    }

    @Test
    void rejectsMoveAfterGameFinished() {
        Game game = new Game("g1");
        game.applyMove(Symbol.X, 0);
        game.applyMove(Symbol.O, 3);
        game.applyMove(Symbol.X, 1);
        game.applyMove(Symbol.O, 4);
        game.applyMove(Symbol.X, 2); // X wins

        assertThatThrownBy(() -> game.applyMove(Symbol.O, 5))
                .isInstanceOf(InvalidMoveException.class)
                .hasMessageContaining("finished");
    }
}
