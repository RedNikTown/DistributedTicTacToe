package org.example.session.simulation;

import org.example.engine.model.Game;
import org.example.session.config.SimulationProperties;
import org.example.session.model.GameStatus;
import org.example.session.model.Session;
import org.example.session.model.Symbol;
import org.example.session.engine.EngineClient;
import org.example.session.engine.EngineGameState;
import org.example.session.sse.SessionEventPublisher;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies that {@link GameSimulator} drives a session to a terminal state.
 *
 * <p>The {@link EngineClient} is faked using the engine's real {@link Game} domain
 * (available here as a test dependency), so the orchestration is exercised against
 * authentic rules without going over HTTP. The simulator method is invoked directly
 * so it runs synchronously on the test thread.
 */
class GameSimulatorTest {

    @Test
    void simulatesAFullGameToATerminalState() {
        FakeEngineClient engine = new FakeEngineClient();
        GameSimulator simulator = new GameSimulator(
                engine,
                new RuleBasedMoveStrategy(),
                new SessionEventPublisher(),
                new SimulationProperties(0));

        // Arrange a session initialized against the fake engine, as SessionService would.
        EngineGameState initial = engine.createGame("s1");
        Session session = new Session(initial.gameId());
        session.updateGameState(initial.status(), initial.board(), initial.winner(), initial.nextTurn());

        simulator.simulate(session);

        assertThat(session.getStatus().isTerminal()).isTrue();
        assertThat(session.getSimulationState()).isEqualTo(Session.SimulationState.COMPLETED);
        // A finished game has between 5 (fastest win) and 9 (full board) moves.
        assertThat(session.getMoves().size()).isBetween(5, 9);
        assertThat(session.getNextTurn()).isNull();
        if (session.getStatus() == GameStatus.DRAW) {
            assertThat(session.getWinner()).isNull();
        } else {
            assertThat(session.getWinner()).isNotNull();
        }
        // Move history is numbered in play order.
        for (int i = 0; i < session.getMoves().size(); i++) {
            assertThat(session.getMoves().get(i).moveNumber()).isEqualTo(i + 1);
        }
    }

    /** In-memory {@link EngineClient} backed by the engine's real game rules. */
    private static final class FakeEngineClient implements EngineClient {

        private final Map<String, Game> games = new HashMap<>();

        @Override
        public EngineGameState createGame(String gameId) {
            Game game = new Game(gameId);
            games.put(gameId, game);
            return toState(game);
        }

        @Override
        public EngineGameState applyMove(String gameId, Symbol symbol, int position) {
            Game game = games.get(gameId);
            game.applyMove(org.example.engine.model.Symbol.valueOf(symbol.name()), position);
            return toState(game);
        }

        @Override
        public EngineGameState getGame(String gameId) {
            return toState(games.get(gameId));
        }

        private EngineGameState toState(Game game) {
            return new EngineGameState(
                    game.getId(),
                    GameStatus.valueOf(game.getStatus().name()),
                    toSessionSymbol(game.getWinner()),
                    toSessionSymbol(game.getNextTurn()),
                    game.getBoard(),
                    game.getMoveCount());
        }

        private Symbol toSessionSymbol(org.example.engine.model.Symbol symbol) {
            return symbol == null ? null : Symbol.valueOf(symbol.name());
        }
    }
}
