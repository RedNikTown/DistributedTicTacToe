package org.example.engine.dto;

/**
 * Optional body for creating a game. When {@code gameId} is provided the caller
 * (typically the Session Service) controls the id so it can reuse its own
 * session id as the game id; otherwise the engine generates one.
 */
public record CreateGameRequest(String gameId) {
}
