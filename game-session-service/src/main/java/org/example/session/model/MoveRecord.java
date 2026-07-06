package org.example.session.model;

/**
 * A single entry in a session's move history.
 *
 * @param moveNumber 1-based order in which the move was played
 * @param symbol     the player who moved
 * @param position   the board cell that was filled (0..8)
 */
public record MoveRecord(int moveNumber, Symbol symbol, int position) {
}
