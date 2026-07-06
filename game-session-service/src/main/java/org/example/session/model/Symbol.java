package org.example.session.model;

/**
 * Player marks as understood by the session service. Mirrors the engine's symbols.
 */
public enum Symbol {
    X,
    O;

    public Symbol opponent() {
        return this == X ? O : X;
    }
}
