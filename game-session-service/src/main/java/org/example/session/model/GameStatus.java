package org.example.session.model;

/**
 * Game lifecycle state as reported by the engine and mirrored in the session.
 */
public enum GameStatus {
    IN_PROGRESS,
    X_WON,
    O_WON,
    DRAW;

    public boolean isTerminal() {
        return this != IN_PROGRESS;
    }
}
