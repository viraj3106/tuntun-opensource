package com.tuntun.ast;

import java.util.List;

public sealed interface Stmt permits
    Stmt.Set,
    Stmt.Print,
    Stmt.FixWord,
    Stmt.If,
    Stmt.Repeat,
    Stmt.While,
    Stmt.Break,
    Stmt.Continue,
    Stmt.ForEach,
    Stmt.Define,
    Stmt.Return,
    Stmt.ExprStmt,
    Stmt.Ask,
    Stmt.Convert,
    Stmt.ReadFile,
    Stmt.WriteFile,
    Stmt.Append,
    Stmt.Prepend,
    Stmt.SetItem,
    Stmt.Put,
    Stmt.Sort,
    Stmt.Reverse,
    Stmt.DrawCircle,
    Stmt.DrawBox,
    Stmt.SetColor,
    Stmt.Wait,
    Stmt.Fetch,
    Stmt.Post,
    Stmt.TryCatch,
    Stmt.Block {

    record Set(String name, Expr value, int line, int column) implements Stmt {}

    record Print(Expr value, int line, int column) implements Stmt {}

    record FixWord(Expr text, Expr x, Expr y, int line, int column) implements Stmt {}

    record If(Expr condition, Stmt.Block thenBranch, Stmt.Block elseBranch, int line, int column) implements Stmt {}

    record Repeat(Expr count, Stmt.Block body, int line, int column) implements Stmt {}

    record While(Expr condition, Stmt.Block body, int line, int column) implements Stmt {}

    record Break(int line, int column) implements Stmt {}

    record Continue(int line, int column) implements Stmt {}

    record ForEach(String varName, Expr iterable, Stmt.Block body, int line, int column) implements Stmt {}

    record Define(String name, List<String> params, Stmt.Block body, int line, int column) implements Stmt {}

    record Return(Expr value, int line, int column) implements Stmt {}

    record ExprStmt(Expr expr, int line, int column) implements Stmt {}

    record Ask(Expr prompt, String varName, String targetType, int line, int column) implements Stmt {}

    record Convert(String varName, String targetType, int line, int column) implements Stmt {}

    record ReadFile(Expr path, String varName, int line, int column) implements Stmt {}

    record WriteFile(Expr content, Expr path, int line, int column) implements Stmt {}

    record Append(Expr value, Expr list, int line, int column) implements Stmt {}

    record Prepend(Expr value, Expr list, int line, int column) implements Stmt {}

    record SetItem(Expr index, Expr list, Expr value, int line, int column) implements Stmt {}

    record Put(Expr key, Expr value, Expr map, int line, int column) implements Stmt {}

    record Sort(Expr list, int line, int column) implements Stmt {}

    record Reverse(Expr list, int line, int column) implements Stmt {}

    record DrawCircle(Expr x, Expr y, Expr size, int line, int column) implements Stmt {}

    record DrawBox(Expr x, Expr y, Expr w, Expr h, int line, int column) implements Stmt {}

    record SetColor(Expr color, int line, int column) implements Stmt {}

    record Wait(Expr seconds, int line, int column) implements Stmt {}

    record Fetch(Expr url, String varName, int line, int column) implements Stmt {}

    record Post(Expr body, Expr url, String varName, int line, int column) implements Stmt {}

    record TryCatch(Stmt.Block tryBlock, String errVar, Stmt.Block catchBlock, int line, int column) implements Stmt {}

    record Block(List<Stmt> statements) implements Stmt {}
}
