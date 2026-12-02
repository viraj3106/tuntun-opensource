package com.tuntun.typechecker;

public enum Type {
    INT,
    FLOAT,
    STRING,
    BOOLEAN,
    LIST,
    MAP,
    ANY;

    public boolean isNumeric() {
        return this == INT || this == FLOAT || this == ANY;
    }
}
