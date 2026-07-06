package org.example.session.engine;

import org.example.session.model.Symbol;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * {@link EngineClient} backed by Spring's {@link RestClient}.
 *
 * <p>Any transport failure or non-2xx response is wrapped in an
 * {@link EngineCommunicationException} so callers deal with a single,
 * meaningful failure type instead of low-level HTTP exceptions.
 */
@Component
public class RestEngineClient implements EngineClient {

    private final RestClient restClient;

    public RestEngineClient(RestClient engineRestClient) {
        this.restClient = engineRestClient;
    }

    @Override
    public EngineGameState createGame(String gameId) {
        try {
            return restClient.post()
                    .uri("/games")
                    .body(new CreateGameBody(gameId))
                    .retrieve()
                    .body(EngineGameState.class);
        } catch (RestClientException ex) {
            throw new EngineCommunicationException("Failed to create game '" + gameId + "' in engine", ex);
        }
    }

    @Override
    public EngineGameState applyMove(String gameId, Symbol symbol, int position) {
        try {
            return restClient.post()
                    .uri("/games/{gameId}/move", gameId)
                    .body(new MoveBody(symbol, position))
                    .retrieve()
                    .body(EngineGameState.class);
        } catch (RestClientException ex) {
            throw new EngineCommunicationException(
                    "Failed to apply move " + symbol + "@" + position + " for game '" + gameId + "'", ex);
        }
    }

    @Override
    public EngineGameState getGame(String gameId) {
        try {
            return restClient.get()
                    .uri("/games/{gameId}", gameId)
                    .retrieve()
                    .body(EngineGameState.class);
        } catch (RestClientException ex) {
            throw new EngineCommunicationException("Failed to fetch game '" + gameId + "' from engine", ex);
        }
    }

    /** Request body for creating a game in the engine. */
    private record CreateGameBody(String gameId) {
    }

    /** Request body for applying a move in the engine. */
    private record MoveBody(Symbol symbol, int position) {
    }
}
