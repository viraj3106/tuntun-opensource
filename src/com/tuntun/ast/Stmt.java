package com.tuntun.ast;

import java.util.List;

public sealed interface Stmt permits
    Stmt.Set,
    Stmt.Print,
    Stmt.FixWord,
    Stmt.If,
    Stmt.Repeat,
    Stmt.ForEach,
    Stmt.Define,
    Stmt.Return,
    Stmt.ExprStmt,
    Stmt.Ask,
    Stmt.ReadFile,
    Stmt.WriteFile,
    Stmt.Block {

    record Set(String name, Expr value, int line, int column) implements Stmt {}

    record Print(Expr value, int line, int column) implements Stmt {}

    record FixWord(Expr text, Expr x, Expr y, int line, int column) implements Stmt {}

    record If(Expr condition, Stmt.Block thenBranch, Stmt.Block elseBranch, int line, int column) implements Stmt {}

    record Repeat(Expr count, Stmt.Block body, int line, int column) implements Stmt {}

    record ForEach(String varName, Expr iterable, Stmt.Block body, int line, int column) implements Stmt {}

    record Define(String name, List<String> params, Stmt.Block body, int line, int column) implements Stmt {}

    record Return(Expr value, int line, int column) implements Stmt {}

    record ExprStmt(Expr expr, int line, int column) implements Stmt {}

    record Ask(Expr prompt, String varName, int line, int column) implements Stmt {}

    record ReadFile(Expr path, String varName, int line, int column) implements Stmt {}

    record WriteFile(Expr content, Expr path, int line, int column) implements Stmt {}

    record Block(List<Stmt> statements) implements Stmt {}
}
