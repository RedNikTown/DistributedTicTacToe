package org.example.engine.repository;

import org.example.engine.model.Game;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory store of games, keyed by game id.
 *
 * <p>Backed by a {@link ConcurrentHashMap} so lookups and creates are safe under
 * concurrent access. Per-game mutation safety is handled inside {@link Game} itself.
 */
@Repository
public class GameRepository {

    private final ConcurrentHashMap<String, Game> games = new ConcurrentHashMap<>();

    public Optional<Game> findById(String gameId) {
        return Optional.ofNullable(games.get(gameId));
    }

    public boolean exists(String gameId) {
        return games.containsKey(gameId);
    }

    /**
     * Atomically create a game only if one does not already exist for the id.
     *
     * @return the newly created game, or {@code null} if the id was already taken.
     */
    public Game createIfAbsent(String gameId) {
        Game created = new Game(gameId);
        Game previous = games.putIfAbsent(gameId, created);
        return previous == null ? created : null;
    }
}
