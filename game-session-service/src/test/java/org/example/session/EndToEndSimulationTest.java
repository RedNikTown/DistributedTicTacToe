package org.example.session;

import org.example.engine.GameEngineApplication;
import org.example.session.dto.SessionResponse;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Full-flow integration test. It boots the <em>real</em> Game Engine Service and the
 * <em>real</em> Game Session Service as two independent HTTP servers on random ports,
 * points the session service at the engine, and drives a complete automated game:
 * session creation &rarr; simulation &rarr; outcome. This exercises the actual REST
 * round-trip between the two microservices.
 *
 * <p>Both apps are launched with command-line property overrides (highest precedence)
 * so behaviour does not depend on which {@code application.yml} wins on the shared
 * test classpath.
 */
class EndToEndSimulationTest {

    private static ConfigurableApplicationContext engineContext;
    private static ConfigurableApplicationContext sessionContext;
    private static RestClient http;
    private static String sessionBaseUrl;

    @BeforeAll
    static void startServices() {
        engineContext = new SpringApplicationBuilder(GameEngineApplication.class)
                .run("--server.port=0");
        int enginePort = portOf(engineContext);

        sessionContext = new SpringApplicationBuilder(GameSessionApplication.class)
                .run("--server.port=0",
                        "--engine.base-url=http://localhost:" + enginePort,
                        "--session.simulation.move-delay-ms=0");
        int sessionPort = portOf(sessionContext);

        sessionBaseUrl = "http://localhost:" + sessionPort;
        http = RestClient.create();
    }

    @AfterAll
    static void stopServices() {
        if (sessionContext != null) {
            sessionContext.close();
        }
        if (engineContext != null) {
            engineContext.close();
        }
    }

    @Test
    void playsAFullAutomatedGameEndToEnd() {
        // 1. Create a session (also creates the backing game in the engine).
        ResponseEntity<SessionResponse> created = http.post()
                .uri(sessionBaseUrl + "/sessions")
                .retrieve()
                .toEntity(SessionResponse.class);

        assertThat(created.getStatusCode().value()).isEqualTo(201);
        SessionResponse session = created.getBody();
        assertThat(session).isNotNull();
        assertThat(session.status().name()).isEqualTo("IN_PROGRESS");
        assertThat(session.board()).containsOnly("");
        assertThat(session.moves()).isEmpty();

        String sessionId = session.sessionId();

        // 2. Trigger the simulation (runs asynchronously on the server).
        ResponseEntity<SessionResponse> accepted = http.post()
                .uri(sessionBaseUrl + "/sessions/{id}/simulate", sessionId)
                .retrieve()
                .toEntity(SessionResponse.class);
        assertThat(accepted.getStatusCode().value()).isEqualTo(202);

        // 3. Poll until the simulation has completed.
        SessionResponse finalState = awaitCompletion(sessionId, Duration.ofSeconds(10));

        // 4. Assert a coherent terminal outcome.
        assertThat(finalState.status().isTerminal()).isTrue();
        assertThat(finalState.moves().size()).isBetween(5, 9);
        assertThat(finalState.nextTurn()).isNull();
        switch (finalState.status()) {
            case X_WON -> assertThat(finalState.winner().name()).isEqualTo("X");
            case O_WON -> assertThat(finalState.winner().name()).isEqualTo("O");
            case DRAW -> assertThat(finalState.winner()).isNull();
            default -> throw new AssertionError("Unexpected terminal status: " + finalState.status());
        }
        // Moves alternate starting with X.
        for (int i = 0; i < finalState.moves().size(); i++) {
            String expected = (i % 2 == 0) ? "X" : "O";
            assertThat(finalState.moves().get(i).symbol().name()).isEqualTo(expected);
        }
    }

    @Test
    void rejectsSimulatingTheSameSessionTwice() {
        SessionResponse session = http.post()
                .uri(sessionBaseUrl + "/sessions")
                .retrieve()
                .toEntity(SessionResponse.class)
                .getBody();
        String sessionId = session.sessionId();

        http.post().uri(sessionBaseUrl + "/sessions/{id}/simulate", sessionId)
                .retrieve().toBodilessEntity();
        awaitCompletion(sessionId, Duration.ofSeconds(10));

        // A second simulation must be rejected with 409 Conflict.
        HttpStatusCode status = statusOfFailedPost(sessionBaseUrl + "/sessions/" + sessionId + "/simulate");
        assertThat(status.value()).isEqualTo(409);
    }

    @Test
    void returns404ForUnknownSession() {
        HttpStatusCode status = statusOfFailedGet(sessionBaseUrl + "/sessions/does-not-exist");
        assertThat(status.value()).isEqualTo(404);
    }

    private SessionResponse awaitCompletion(String sessionId, Duration timeout) {
        Instant deadline = Instant.now().plus(timeout);
        SessionResponse state;
        do {
            state = http.get()
                    .uri(sessionBaseUrl + "/sessions/{id}", sessionId)
                    .retrieve()
                    .body(SessionResponse.class);
            if (state.simulationState() == org.example.session.model.Session.SimulationState.COMPLETED) {
                return state;
            }
            sleep(50);
        } while (Instant.now().isBefore(deadline));
        throw new AssertionError("Simulation did not complete within " + timeout);
    }

    private HttpStatusCode statusOfFailedGet(String url) {
        try {
            http.get().uri(url).retrieve().toBodilessEntity();
            throw new AssertionError("Expected the request to fail: " + url);
        } catch (RestClientResponseException ex) {
            return ex.getStatusCode();
        }
    }

    private HttpStatusCode statusOfFailedPost(String url) {
        try {
            http.post().uri(url).retrieve().toBodilessEntity();
            throw new AssertionError("Expected the request to fail: " + url);
        } catch (RestClientResponseException ex) {
            return ex.getStatusCode();
        }
    }

    private static int portOf(ConfigurableApplicationContext context) {
        Integer port = context.getEnvironment().getProperty("local.server.port", Integer.class);
        if (port == null) {
            throw new IllegalStateException("Web server port not available");
        }
        return port;
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
