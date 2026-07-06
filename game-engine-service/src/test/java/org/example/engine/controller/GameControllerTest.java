package org.example.engine.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Web-layer tests for {@link GameController}, including the error contract.
 */
@SpringBootTest
@AutoConfigureMockMvc
class GameControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createsGameWithProvidedId() throws Exception {
        mockMvc.perform(post("/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"gameId\":\"web-1\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.endsWith("/games/web-1")))
                .andExpect(jsonPath("$.gameId", is("web-1")))
                .andExpect(jsonPath("$.status", is("IN_PROGRESS")))
                .andExpect(jsonPath("$.nextTurn", is("X")))
                .andExpect(jsonPath("$.moveCount", is(0)));
    }

    @Test
    void createsGameWithGeneratedIdWhenNoBody() throws Exception {
        mockMvc.perform(post("/games"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.gameId", is(notNullValue())));
    }

    @Test
    void appliesMoveAndReportsUpdatedState() throws Exception {
        mockMvc.perform(post("/games").contentType(MediaType.APPLICATION_JSON)
                .content("{\"gameId\":\"web-move\"}")).andExpect(status().isCreated());

        mockMvc.perform(post("/games/web-move/move")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"symbol\":\"X\",\"position\":0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.board[0]", is("X")))
                .andExpect(jsonPath("$.nextTurn", is("O")))
                .andExpect(jsonPath("$.moveCount", is(1)));
    }

    @Test
    void returnsFullGameStateOnGet() throws Exception {
        mockMvc.perform(post("/games").contentType(MediaType.APPLICATION_JSON)
                .content("{\"gameId\":\"web-get\"}")).andExpect(status().isCreated());

        mockMvc.perform(get("/games/web-get"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gameId", is("web-get")))
                .andExpect(jsonPath("$.board.length()", is(9)));
    }

    @Test
    void returns404ForUnknownGame() throws Exception {
        mockMvc.perform(get("/games/does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title", is("Game not found")));
    }

    @Test
    void returns409ForOccupiedCell() throws Exception {
        mockMvc.perform(post("/games").contentType(MediaType.APPLICATION_JSON)
                .content("{\"gameId\":\"web-conflict\"}")).andExpect(status().isCreated());
        mockMvc.perform(post("/games/web-conflict/move").contentType(MediaType.APPLICATION_JSON)
                .content("{\"symbol\":\"X\",\"position\":0}")).andExpect(status().isOk());

        // O tries to take the same cell (also happens to be X's turn again, but occupancy is reported)
        mockMvc.perform(post("/games/web-conflict/move")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"symbol\":\"O\",\"position\":0}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title", is("Invalid move")));
    }

    @Test
    void returns400ForInvalidPosition() throws Exception {
        mockMvc.perform(post("/games").contentType(MediaType.APPLICATION_JSON)
                .content("{\"gameId\":\"web-badpos\"}")).andExpect(status().isCreated());

        mockMvc.perform(post("/games/web-badpos/move")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"symbol\":\"X\",\"position\":42}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title", is("Validation failed")));
    }

    @Test
    void returns409ForDuplicateGameId() throws Exception {
        mockMvc.perform(post("/games").contentType(MediaType.APPLICATION_JSON)
                .content("{\"gameId\":\"web-dup\"}")).andExpect(status().isCreated());

        mockMvc.perform(post("/games").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"gameId\":\"web-dup\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title", is("Game already exists")));
    }
}
