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
    REMAINDER,
    OF,
    DIVIDED,
    POWER,
    SQUARE,
    ROOT,
    ABSOLUTE,
    ROUND,
    FLOOR,
    CEILING,
    MINIMUM,
    MAXIMUM,
    TRIM,
    SUBSTRING,
    REPLACE,
    FIND,

    // Control flow
    IF,
    ELSE,
    IS,
    GREATER,
    LESS,
    EQUAL,
    THAN,
    OR,
    NOT,
    REPEAT,
    TIMES,
    WHILE,
    BREAK,
    CONTINUE,
    FOR,
    EACH,
    IN,

    // Lists, Maps & helpers
    APPEND,
    PREPEND,
    POP,
    DEQUEUE,
    GET,
    ITEM,
    LENGTH,
    PUT,
    AS,
    HAS,
    SORT,
    REVERSE,
    UPPERCASE,
    LOWERCASE,
    SPLIT,
    JOIN,
    WITH,
    CONTAINS,
    CONVERT,
    INTEGER,
    DECIMAL,
    TEXT,
    TYPE,
    DRAW,
    CIRCLE,
    BOX,
    SIZE,
    COLOR,
    WAIT,
    SECONDS,
    FETCH,
    POST,
    TRY,
    CATCH,
    RANDOM,
    BETWEEN,
    CURRENT,
    DATE,
    TIME,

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
