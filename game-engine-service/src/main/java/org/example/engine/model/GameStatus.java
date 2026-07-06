package org.example.engine.model;

/**
 * Lifecycle state of a game.
 */
public enum GameStatus {
    IN_PROGRESS,
    X_WON,
    O_WON,
    DRAW;

    /** @return {@code true} once the game has finished and no further moves are allowed. */
    public boolean isTerminal() {
        return this != IN_PROGRESS;
    }

    /** @return the winning status for the given symbol, e.g. {@code X -> X_WON}. */
    public static GameStatus wonBy(Symbol symbol) {
        return symbol == Symbol.X ? X_WON : O_WON;
    }
}
