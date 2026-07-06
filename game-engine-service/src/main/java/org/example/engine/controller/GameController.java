package org.example.engine.controller;

import jakarta.validation.Valid;
import org.example.engine.model.Game;
import org.example.engine.service.GameService;
import org.example.engine.dto.CreateGameRequest;
import org.example.engine.dto.GameResponse;
import org.example.engine.dto.MoveRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

/**
 * REST API for the Game Engine Service.
 */
@RestController
@RequestMapping("/games")
public class GameController {

    private final GameService gameService;

    public GameController(GameService gameService) {
        this.gameService = gameService;
    }

    /**
     * Create (initialize) a game. The body is optional; when a {@code gameId} is
     * supplied it is used verbatim so the session id and game id can match.
     */
    @PostMapping
    public ResponseEntity<GameResponse> createGame(@RequestBody(required = false) CreateGameRequest request,
                                                   UriComponentsBuilder uriBuilder) {
        String requestedId = request == null ? null : request.gameId();
        Game game = gameService.createGame(requestedId);

        URI location = uriBuilder.path("/games/{gameId}").buildAndExpand(game.getId()).toUri();
        return ResponseEntity.created(location).body(GameResponse.from(game));
    }

    /** Retrieve the current board and status of a game. */
    @GetMapping("/{gameId}")
    public GameResponse getGame(@PathVariable String gameId) {
        return GameResponse.from(gameService.getGame(gameId));
    }

    /** Validate and apply a move, returning the resulting game state. */
    @PostMapping("/{gameId}/move")
    public GameResponse move(@PathVariable String gameId, @Valid @RequestBody MoveRequest request) {
        Game game = gameService.applyMove(gameId, request.symbol(), request.position());
        return GameResponse.from(game);
    }
}
