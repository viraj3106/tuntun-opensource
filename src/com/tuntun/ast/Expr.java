package com.tuntun.ast;

import java.util.List;

public sealed interface Expr permits
    Expr.Literal,
    Expr.Variable,
    Expr.Binary,
    Expr.Comparison,
    Expr.Logical,
    Expr.Not,
    Expr.ListLiteral,
    Expr.MapLiteral,
    Expr.GetItem,
    Expr.MapGet,
    Expr.MapHas,
    Expr.Pop,
    Expr.Dequeue,
    Expr.LengthOf,
    Expr.UnaryStr,
    Expr.Split,
    Expr.Join,
    Expr.Contains,
    Expr.Call {

    record Literal(Object value, int line, int column) implements Expr {}

    record Variable(String name, int line, int column) implements Expr {}

    enum BinaryOp {
        ADD, SUBTRACT, MULTIPLY, DIVIDE, MOD
    }

    record Binary(BinaryOp op, Expr left, Expr right, int line, int column) implements Expr {}

    enum CompareOp {
        GREATER, LESS, EQUAL
    }

    record Comparison(CompareOp op, Expr left, Expr right, int line, int column) implements Expr {}

    enum LogicalOp {
        AND, OR
    }

    record Logical(LogicalOp op, Expr left, Expr right, int line, int column) implements Expr {}

    record Not(Expr operand, int line, int column) implements Expr {}

    record ListLiteral(List<Expr> elements, int line, int column) implements Expr {}

    record MapLiteral(int line, int column) implements Expr {}

    record GetItem(Expr index, Expr target, int line, int column) implements Expr {}

    record MapGet(Expr key, Expr map, int line, int column) implements Expr {}

    record MapHas(Expr key, Expr map, int line, int column) implements Expr {}

    record Pop(Expr list, int line, int column) implements Expr {}

    record Dequeue(Expr list, int line, int column) implements Expr {}

    record LengthOf(Expr target, int line, int column) implements Expr {}

    enum StrOp { UPPERCASE, LOWERCASE }

    record UnaryStr(StrOp op, Expr target, int line, int column) implements Expr {}

    record Split(Expr target, Expr delim, int line, int column) implements Expr {}

    record Join(Expr list, Expr delim, int line, int column) implements Expr {}

    record Contains(Expr needle, Expr haystack, int line, int column) implements Expr {}

    record Call(String name, List<Expr> arguments, int line, int column) implements Expr {}
}
