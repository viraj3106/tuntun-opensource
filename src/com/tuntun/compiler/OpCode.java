package com.tuntun.compiler;

public enum OpCode {
    CONST,
    LOAD,
    STORE,
    ADD,
    SUB,
    MUL,
    DIV,
    CMP_GT,
    CMP_LT,
    CMP_EQ,
    JUMP,
    JUMP_IF_FALSE,
    PRINT,
    FIX_WORD,
    MAKE_LIST,
    LIST_LEN,
    LIST_GET,
    CALL,
    RETURN,
    POP,
    ASK,
    READ_FILE,
    WRITE_FILE,
    HALT
}
