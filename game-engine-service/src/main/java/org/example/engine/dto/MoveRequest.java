package org.example.engine.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.example.engine.model.Symbol;

/**
 * A move request: which player and which cell (0..8).
 */
public record MoveRequest(
        @NotNull(message = "symbol is required") Symbol symbol,
        @NotNull(message = "position is required")
        @Min(value = 0, message = "position must be >= 0")
        @Max(value = 8, message = "position must be <= 8")
        Integer position
) {
}
