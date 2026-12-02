package com.tuntun.lexer;

public enum TokenType {
    // Program structure
    START,
    END,

    // Statements & keywords
    SET,
    TO,
    PRINT,
    FIX,
    A,
    WORD,
    AT,
    ASK,
    INTO,
    READ,
    WRITE,
    FILE,

    // Math keywords
    ADD,
    AND,
    SUBTRACT,
    FROM,
    MULTIPLY,
    BY,
    DIVIDE,

    // Control flow
    IF,
    ELSE,
    IS,
    GREATER,
    LESS,
    EQUAL,
    THAN,
    REPEAT,
    TIMES,
    FOR,
    EACH,
    IN,

    // Functions
    DEFINE,
    RETURN,

    // Literals & identifiers
    NUMBER,
    STRING,
    BOOLEAN,
    IDENTIFIER,

    // Punctuation
    LBRACE,    // {
    RBRACE,    // }
    LPAREN,    // (
    RPAREN,    // )
    LBRACKET,  // [
    RBRACKET,  // ]
    COMMA,     // ,

    // Special
    NEWLINE,
    EOF
}
