package com.tuntun.ast;

import java.util.List;

public sealed interface Expr permits
    Expr.Literal,
    Expr.Variable,
    Expr.Binary,
    Expr.Comparison,
    Expr.ListLiteral,
    Expr.Call {

    record Literal(Object value, int line, int column) implements Expr {}

    record Variable(String name, int line, int column) implements Expr {}

    enum BinaryOp {
        ADD, SUBTRACT, MULTIPLY, DIVIDE
    }

    record Binary(BinaryOp op, Expr left, Expr right, int line, int column) implements Expr {}

    enum CompareOp {
        GREATER, LESS, EQUAL
    }

    record Comparison(CompareOp op, Expr left, Expr right, int line, int column) implements Expr {}

    record ListLiteral(List<Expr> elements, int line, int column) implements Expr {}

    record Call(String name, List<Expr> arguments, int line, int column) implements Expr {}
}
