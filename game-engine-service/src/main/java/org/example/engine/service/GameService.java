package org.example.engine.service;

import org.example.engine.model.Game;
import org.example.engine.model.Symbol;
import org.example.engine.exception.GameAlreadyExistsException;
import org.example.engine.exception.GameNotFoundException;
import org.example.engine.repository.GameRepository;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Application service coordinating game creation, retrieval and move application.
 */
@Service
public class GameService {

    private final GameRepository repository;

    public GameService(GameRepository repository) {
        this.repository = repository;
    }

    /**
     * Create a new game. If {@code requestedId} is blank a random id is generated.
     *
     * @throws GameAlreadyExistsException if the requested id is already in use
     */
    public Game createGame(String requestedId) {
        String gameId = (requestedId == null || requestedId.isBlank())
                ? UUID.randomUUID().toString()
                : requestedId;

        Game game = repository.createIfAbsent(gameId);
        if (game == null) {
            throw new GameAlreadyExistsException(gameId);
        }
        return game;
    }

    /** @throws GameNotFoundException if no game exists for the id */
    public Game getGame(String gameId) {
        return repository.findById(gameId)
                .orElseThrow(() -> new GameNotFoundException(gameId));
    }

    /**
     * Apply a move to an existing game and return the updated game.
     *
     * @throws GameNotFoundException if the game does not exist
     * @throws org.example.engine.exception.InvalidMoveException if the move is illegal
     */
    public Game applyMove(String gameId, Symbol symbol, int position) {
        Game game = getGame(gameId);
        game.applyMove(symbol, position);
        return game;
    }
}
