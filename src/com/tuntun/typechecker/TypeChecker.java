package com.tuntun.typechecker;

import com.tuntun.ast.Expr;
import com.tuntun.ast.Stmt;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TypeChecker {
    private final Map<String, Type> variables = new HashMap<>();

    public void check(List<Stmt> statements) {
        for (Stmt stmt : statements) {
            checkStmt(stmt);
        }
    }

    private void checkStmt(Stmt stmt) {
        switch (stmt) {
            case Stmt.Set s -> {
                Type valType = checkExpr(s.value());
                variables.put(s.name(), valType);
            }
            case Stmt.Print p -> checkExpr(p.value());
            case Stmt.FixWord f -> {
                Type textType = checkExpr(f.text());
                if (textType != Type.STRING) {
                    throw error(f.line(), f.column(), "'fix a word' expects a text string, got " + textType);
                }
                Type xType = checkExpr(f.x());
                Type yType = checkExpr(f.y());
                if (!xType.isNumeric() || !yType.isNumeric()) {
                    throw error(f.line(), f.column(), "'fix a word' coordinates must be numbers.");
                }
            }
            case Stmt.If i -> {
                Type condType = checkExpr(i.condition());
                if (condType != Type.BOOLEAN) {
                    throw error(i.line(), i.column(), "'if' condition must be a boolean, got " + condType);
                }
                checkStmt(i.thenBranch());
                if (i.elseBranch() != null) {
                    checkStmt(i.elseBranch());
                }
            }
            case Stmt.Repeat r -> {
                Type countType = checkExpr(r.count());
                if (countType != Type.INT && countType != Type.ANY) {
                    throw error(r.line(), r.column(), "'repeat' count must be an integer, got " + countType);
                }
                checkStmt(r.body());
            }
            case Stmt.While w -> {
                Type condType = checkExpr(w.condition());
                if (condType != Type.BOOLEAN && condType != Type.ANY) {
                    throw error(w.line(), w.column(), "'while' condition must be a boolean, got " + condType);
                }
                checkStmt(w.body());
            }
            case Stmt.Break ignored -> {}
            case Stmt.Continue ignored -> {}
            case Stmt.Append ap -> {
                checkExpr(ap.value());
                Type listType = checkExpr(ap.list());
                if (listType != Type.LIST && listType != Type.ANY) {
                    throw error(ap.line(), ap.column(), "'append' requires a list, got " + listType);
                }
            }
            case Stmt.Prepend pr -> {
                checkExpr(pr.value());
                Type listType = checkExpr(pr.list());
                if (listType != Type.LIST && listType != Type.ANY) {
                    throw error(pr.line(), pr.column(), "'prepend' requires a list, got " + listType);
                }
            }
            case Stmt.Put put -> {
                checkExpr(put.key());
                checkExpr(put.value());
                checkExpr(put.map());
            }
            case Stmt.Sort s -> checkExpr(s.list());
            case Stmt.Reverse r -> checkExpr(r.list());
            case Stmt.DrawCircle dc -> { checkExpr(dc.x()); checkExpr(dc.y()); checkExpr(dc.size()); }
            case Stmt.DrawBox db -> { checkExpr(db.x()); checkExpr(db.y()); checkExpr(db.w()); checkExpr(db.h()); }
            case Stmt.SetColor sc -> checkExpr(sc.color());
            case Stmt.Wait w -> checkExpr(w.seconds());
            case Stmt.Fetch f -> { checkExpr(f.url()); variables.put(f.varName(), Type.STRING); }
            case Stmt.Post p -> { checkExpr(p.body()); checkExpr(p.url()); variables.put(p.varName(), Type.STRING); }
            case Stmt.TryCatch tc -> {
                checkStmt(tc.tryBlock());
                variables.put(tc.errVar(), Type.STRING);
                checkStmt(tc.catchBlock());
            }
            case Stmt.SetItem si -> {
                Type idxType = checkExpr(si.index());
                if (!idxType.isNumeric()) {
                    throw error(si.line(), si.column(), "'set item' index must be a number.");
                }
                checkExpr(si.list());
                checkExpr(si.value());
            }
            case Stmt.ForEach fe -> {
                Type iterType = checkExpr(fe.iterable());
                if (iterType != Type.LIST && iterType != Type.ANY) {
                    throw error(fe.line(), fe.column(), "'for each' requires a list, got " + iterType);
                }
                variables.put(fe.varName(), Type.ANY);
                checkStmt(fe.body());
            }
            case Stmt.Define d -> {
                for (String param : d.params()) {
                    variables.put(param, Type.ANY);
                }
                checkStmt(d.body());
            }
            case Stmt.Return ret -> {
                if (ret.value() != null) {
                    checkExpr(ret.value());
                }
            }
            case Stmt.ExprStmt es -> checkExpr(es.expr());
            case Stmt.Ask a -> {
                checkExpr(a.prompt());
                Type t = switch (a.targetType()) {
                    case "integer" -> Type.INT;
                    case "decimal" -> Type.FLOAT;
                    default -> Type.STRING;
                };
                variables.put(a.varName(), t);
            }
            case Stmt.Convert c -> {
                Type t = switch (c.targetType()) {
                    case "integer" -> Type.INT;
                    case "decimal" -> Type.FLOAT;
                    case "boolean" -> Type.BOOLEAN;
                    default -> Type.STRING;
                };
                variables.put(c.varName(), t);
            }
            case Stmt.ReadFile rf -> {
                Type pathType = checkExpr(rf.path());
                if (pathType != Type.STRING && pathType != Type.ANY) {
                    throw error(rf.line(), rf.column(), "'read file' expects a string path.");
                }
                variables.put(rf.varName(), Type.STRING);
            }
            case Stmt.WriteFile wf -> {
                checkExpr(wf.content());
                Type pathType = checkExpr(wf.path());
                if (pathType != Type.STRING && pathType != Type.ANY) {
                    throw error(wf.line(), wf.column(), "'write ... to file' expects a string path.");
                }
            }
            case Stmt.Block b -> {
                for (Stmt inner : b.statements()) {
                    checkStmt(inner);
                }
            }
        }
    }

    private Type checkExpr(Expr expr) {
        return switch (expr) {
            case Expr.Literal lit -> {
                if (lit.value() instanceof Integer) yield Type.INT;
                if (lit.value() instanceof Double) yield Type.FLOAT;
                if (lit.value() instanceof String) yield Type.STRING;
                if (lit.value() instanceof Boolean) yield Type.BOOLEAN;
                throw error(lit.line(), lit.column(), "Unknown literal type.");
            }
            case Expr.Variable var -> {
                Type t = variables.get(var.name());
                if (t == null) {
                    throw error(var.line(), var.column(), "Undefined variable '" + var.name() + "'.");
                }
                yield t;
            }
            case Expr.Binary bin -> {
                Type left = checkExpr(bin.left());
                Type right = checkExpr(bin.right());
                if (bin.op() == Expr.BinaryOp.ADD && left == Type.STRING && right == Type.STRING) {
                    yield Type.STRING;
                }
                if (!left.isNumeric() || !right.isNumeric()) {
                    throw error(bin.line(), bin.column(),
                        "Arithmetic operation requires numbers, got " + left + " and " + right);
                }
                yield (left == Type.FLOAT || right == Type.FLOAT) ? Type.FLOAT : Type.INT;
            }
            case Expr.Comparison cmp -> {
                Type left = checkExpr(cmp.left());
                Type right = checkExpr(cmp.right());
                if (cmp.op() == Expr.CompareOp.EQUAL) {
                    if (left != right && !(left.isNumeric() && right.isNumeric())) {
                        throw error(cmp.line(), cmp.column(),
                            "Cannot compare " + left + " and " + right + " for equality.");
                    }
                } else {
                    if (!left.isNumeric() || !right.isNumeric()) {
                        throw error(cmp.line(), cmp.column(),
                            "Comparison requires numbers, got " + left + " and " + right);
                    }
                }
                yield Type.BOOLEAN;
            }
            case Expr.ListLiteral list -> {
                for (Expr el : list.elements()) {
                    checkExpr(el);
                }
                yield Type.LIST;
            }
            case Expr.Call call -> {
                for (Expr arg : call.arguments()) {
                    checkExpr(arg);
                }
                yield Type.ANY;
            }
            case Expr.Logical log -> {
                checkExpr(log.left());
                checkExpr(log.right());
                yield Type.BOOLEAN;
            }
            case Expr.Not n -> {
                checkExpr(n.operand());
                yield Type.BOOLEAN;
            }
            case Expr.GetItem gi -> {
                checkExpr(gi.index());
                checkExpr(gi.target());
                yield Type.ANY;
            }
            case Expr.LengthOf lo -> {
                checkExpr(lo.target());
                yield Type.INT;
            }
            case Expr.MapLiteral ignored -> Type.MAP;
            case Expr.MapGet mg -> { checkExpr(mg.key()); checkExpr(mg.map()); yield Type.ANY; }
            case Expr.MapHas mh -> { checkExpr(mh.key()); checkExpr(mh.map()); yield Type.BOOLEAN; }
            case Expr.Pop p -> { checkExpr(p.list()); yield Type.ANY; }
            case Expr.Dequeue d -> { checkExpr(d.list()); yield Type.ANY; }
            case Expr.UnaryStr u -> { checkExpr(u.target()); yield Type.STRING; }
            case Expr.UnaryMath m -> { checkExpr(m.target()); yield Type.FLOAT; }
            case Expr.Substring s -> { checkExpr(s.target()); checkExpr(s.start()); checkExpr(s.end()); yield Type.STRING; }
            case Expr.Replace r -> { checkExpr(r.oldStr()); checkExpr(r.newStr()); checkExpr(r.target()); yield Type.STRING; }
            case Expr.Find f -> { checkExpr(f.needle()); checkExpr(f.haystack()); yield Type.INT; }
            case Expr.RandomBetween rb -> { checkExpr(rb.min()); checkExpr(rb.max()); yield Type.INT; }
            case Expr.CurrentDateTime ignored -> Type.STRING;
            case Expr.Split sp -> { checkExpr(sp.target()); checkExpr(sp.delim()); yield Type.LIST; }
            case Expr.Join j -> { checkExpr(j.list()); checkExpr(j.delim()); yield Type.STRING; }
            case Expr.Contains c -> { checkExpr(c.needle()); checkExpr(c.haystack()); yield Type.BOOLEAN; }
        };
    }

    private RuntimeException error(int line, int column, String message) {
        return new RuntimeException(String.format("Type Error at %d:%d: %s", line, column, message));
    }
}
