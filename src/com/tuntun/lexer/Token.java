package com.tuntun.lexer;

public record Token(
    TokenType type,
    String lexeme,
    Object literal,
    int line,
    int column
) {
    @Override
    public String toString() {
        return String.format("%s(%s) at %d:%d", type, lexeme, line, column);
    }
}
