package org.example.engine.model;

/**
 * The two player marks. {@link #X} always moves first.
 */
public enum Symbol {
    X,
    O;

    /** @return the opposing symbol. */
    public Symbol opponent() {
        return this == X ? O : X;
    }
}
