package com.tuntun.compiler;

import com.tuntun.ast.Expr;
import com.tuntun.ast.Stmt;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public class BytecodeCompiler {
    private static class LoopContext {
        final int continueTarget;
        final List<Integer> breakJumps = new ArrayList<>();
        LoopContext(int continueTarget) { this.continueTarget = continueTarget; }
    }

    private final Chunk chunk = new Chunk();
    private final Deque<LoopContext> loops = new ArrayDeque<>();
    private int repeatCounterId = 0;

    public Chunk compile(List<Stmt> statements) {
        for (Stmt stmt : statements) {
            compileStmt(stmt);
        }
        chunk.emit(OpCode.HALT);
        return chunk;
    }

    private void compileStmt(Stmt stmt) {
        switch (stmt) {
            case Stmt.Set s -> {
                compileExpr(s.value());
                chunk.emit(OpCode.STORE, s.name());
            }
            case Stmt.Print p -> {
                compileExpr(p.value());
                chunk.emit(OpCode.PRINT);
            }
            case Stmt.FixWord f -> {
                compileExpr(f.text());
                compileExpr(f.x());
                compileExpr(f.y());
                chunk.emit(OpCode.FIX_WORD);
            }
            case Stmt.If i -> {
                compileExpr(i.condition());
                int jumpIfFalse = chunk.emit(OpCode.JUMP_IF_FALSE, 0);
                compileStmt(i.thenBranch());
                if (i.elseBranch() != null) {
                    int jumpEnd = chunk.emit(OpCode.JUMP, 0);
                    chunk.patch(jumpIfFalse, chunk.size());
                    compileStmt(i.elseBranch());
                    chunk.patch(jumpEnd, chunk.size());
                } else {
                    chunk.patch(jumpIfFalse, chunk.size());
                }
            }
            case Stmt.Repeat r -> {
                String counterVar = "__repeat_" + (repeatCounterId++);
                compileExpr(r.count());
                chunk.emit(OpCode.STORE, counterVar);

                int loopStart = chunk.size();
                chunk.emit(OpCode.LOAD, counterVar);
                chunk.emit(OpCode.CONST, 0);
                chunk.emit(OpCode.CMP_GT);
                int jumpExit = chunk.emit(OpCode.JUMP_IF_FALSE, 0);

                compileStmt(r.body());

                chunk.emit(OpCode.LOAD, counterVar);
                chunk.emit(OpCode.CONST, 1);
                chunk.emit(OpCode.SUB);
                chunk.emit(OpCode.STORE, counterVar);
                chunk.emit(OpCode.JUMP, loopStart);

                chunk.patch(jumpExit, chunk.size());
            }
            case Stmt.While w -> {
                int loopStart = chunk.size();
                LoopContext ctx = new LoopContext(loopStart);
                loops.push(ctx);
                compileExpr(w.condition());
                int jumpExit = chunk.emit(OpCode.JUMP_IF_FALSE, 0);
                compileStmt(w.body());
                chunk.emit(OpCode.JUMP, loopStart);
                int endIp = chunk.size();
                chunk.patch(jumpExit, endIp);
                for (int bj : ctx.breakJumps) chunk.patch(bj, endIp);
                loops.pop();
            }
            case Stmt.Break b -> {
                if (loops.isEmpty()) throw new RuntimeException("Compile Error: 'break' outside loop.");
                loops.peek().breakJumps.add(chunk.emit(OpCode.JUMP, 0));
            }
            case Stmt.Continue c -> {
                if (loops.isEmpty()) throw new RuntimeException("Compile Error: 'continue' outside loop.");
                chunk.emit(OpCode.JUMP, loops.peek().continueTarget);
            }
            case Stmt.Append ap -> {
                compileExpr(ap.list());
                compileExpr(ap.value());
                chunk.emit(OpCode.LIST_APPEND);
            }
            case Stmt.Prepend pr -> {
                compileExpr(pr.list());
                compileExpr(pr.value());
                chunk.emit(OpCode.LIST_PREPEND);
            }
            case Stmt.Put put -> {
                compileExpr(put.map());
                compileExpr(put.key());
                compileExpr(put.value());
                chunk.emit(OpCode.MAP_PUT);
            }
            case Stmt.Sort s -> {
                compileExpr(s.list());
                chunk.emit(OpCode.LIST_SORT);
            }
            case Stmt.Reverse r -> {
                compileExpr(r.list());
                chunk.emit(OpCode.LIST_REVERSE);
            }
            case Stmt.DrawCircle dc -> {
                compileExpr(dc.x());
                compileExpr(dc.y());
                compileExpr(dc.size());
                chunk.emit(OpCode.DRAW_CIRCLE);
            }
            case Stmt.DrawBox db -> {
                compileExpr(db.x());
                compileExpr(db.y());
                compileExpr(db.w());
                compileExpr(db.h());
                chunk.emit(OpCode.DRAW_BOX);
            }
            case Stmt.SetColor sc -> {
                compileExpr(sc.color());
                chunk.emit(OpCode.SET_COLOR);
            }
            case Stmt.Wait w -> {
                compileExpr(w.seconds());
                chunk.emit(OpCode.WAIT);
            }
            case Stmt.Fetch f -> {
                compileExpr(f.url());
                chunk.emit(OpCode.FETCH, f.varName());
            }
            case Stmt.Post p -> {
                compileExpr(p.body());
                compileExpr(p.url());
                chunk.emit(OpCode.POST, p.varName());
            }
            case Stmt.TryCatch tc -> {
                int tryBegin = chunk.emit(OpCode.TRY_BEGIN, 0);
                compileStmt(tc.tryBlock());
                chunk.emit(OpCode.TRY_END);
                int jumpOverCatch = chunk.emit(OpCode.JUMP, 0);
                chunk.patch(tryBegin, chunk.size());
                chunk.emit(OpCode.STORE, tc.errVar());
                compileStmt(tc.catchBlock());
                chunk.patch(jumpOverCatch, chunk.size());
            }
            case Stmt.SetItem si -> {
                compileExpr(si.list());
                compileExpr(si.index());
                compileExpr(si.value());
                chunk.emit(OpCode.LIST_SET);
            }
            case Stmt.ForEach fe -> {
                String listVar = "__list_" + (repeatCounterId);
                String idxVar = "__idx_" + (repeatCounterId++);
                compileExpr(fe.iterable());
                chunk.emit(OpCode.STORE, listVar);
                chunk.emit(OpCode.CONST, 0);
                chunk.emit(OpCode.STORE, idxVar);

                int loopStart = chunk.size();
                chunk.emit(OpCode.LOAD, idxVar);
                chunk.emit(OpCode.LOAD, listVar);
                chunk.emit(OpCode.LIST_LEN);
                chunk.emit(OpCode.CMP_LT);
                int jumpExit = chunk.emit(OpCode.JUMP_IF_FALSE, 0);

                chunk.emit(OpCode.LOAD, listVar);
                chunk.emit(OpCode.LOAD, idxVar);
                chunk.emit(OpCode.LIST_GET);
                chunk.emit(OpCode.STORE, fe.varName());

                compileStmt(fe.body());

                chunk.emit(OpCode.LOAD, idxVar);
                chunk.emit(OpCode.CONST, 1);
                chunk.emit(OpCode.ADD);
                chunk.emit(OpCode.STORE, idxVar);
                chunk.emit(OpCode.JUMP, loopStart);

                chunk.patch(jumpExit, chunk.size());
            }
            case Stmt.Define d -> {
                int jumpOver = chunk.emit(OpCode.JUMP, 0);
                int entryIp = chunk.size();
                chunk.registerFunction(d.name(), entryIp, d.params());
                compileStmt(d.body());
                chunk.emit(OpCode.CONST, 0);
                chunk.emit(OpCode.RETURN);
                chunk.patch(jumpOver, chunk.size());
            }
            case Stmt.Return ret -> {
                if (ret.value() != null) {
                    compileExpr(ret.value());
                } else {
                    chunk.emit(OpCode.CONST, 0);
                }
                chunk.emit(OpCode.RETURN);
            }
            case Stmt.ExprStmt es -> {
                compileExpr(es.expr());
                chunk.emit(OpCode.POP);
            }
            case Stmt.Ask a -> {
                compileExpr(a.prompt());
                chunk.emit(OpCode.ASK, a.varName() + ":" + a.targetType());
            }
            case Stmt.Convert c -> {
                chunk.emit(OpCode.CONVERT, c.varName() + ":" + c.targetType());
            }
            case Stmt.ReadFile rf -> {
                compileExpr(rf.path());
                chunk.emit(OpCode.READ_FILE, rf.varName());
            }
            case Stmt.WriteFile wf -> {
                compileExpr(wf.content());
                compileExpr(wf.path());
                chunk.emit(OpCode.WRITE_FILE);
            }
            case Stmt.Block b -> {
                for (Stmt inner : b.statements()) {
                    compileStmt(inner);
                }
            }
        }
    }

    private void compileExpr(Expr expr) {
        switch (expr) {
            case Expr.Literal lit -> chunk.emit(OpCode.CONST, lit.value());
            case Expr.Variable var -> chunk.emit(OpCode.LOAD, var.name());
            case Expr.Binary bin -> {
                compileExpr(bin.left());
                compileExpr(bin.right());
                switch (bin.op()) {
                    case ADD -> chunk.emit(OpCode.ADD);
                    case SUBTRACT -> chunk.emit(OpCode.SUB);
                    case MULTIPLY -> chunk.emit(OpCode.MUL);
                    case DIVIDE -> chunk.emit(OpCode.DIV);
                    case MOD -> chunk.emit(OpCode.MOD);
                    case POWER -> chunk.emit(OpCode.POWER);
                    case MIN -> chunk.emit(OpCode.MIN);
                    case MAX -> chunk.emit(OpCode.MAX);
                }
            }
            case Expr.Logical log -> {
                compileExpr(log.left());
                compileExpr(log.right());
                chunk.emit(log.op() == Expr.LogicalOp.AND ? OpCode.AND : OpCode.OR);
            }
            case Expr.Not n -> {
                compileExpr(n.operand());
                chunk.emit(OpCode.NOT);
            }
            case Expr.GetItem gi -> {
                compileExpr(gi.target());
                compileExpr(gi.index());
                chunk.emit(OpCode.LIST_GET);
            }
            case Expr.LengthOf lo -> {
                compileExpr(lo.target());
                chunk.emit(OpCode.LEN);
            }
            case Expr.MapLiteral ignored -> chunk.emit(OpCode.MAKE_MAP);
            case Expr.MapGet mg -> {
                compileExpr(mg.map());
                compileExpr(mg.key());
                chunk.emit(OpCode.MAP_GET);
            }
            case Expr.MapHas mh -> {
                compileExpr(mh.map());
                compileExpr(mh.key());
                chunk.emit(OpCode.MAP_HAS);
            }
            case Expr.Pop p -> {
                compileExpr(p.list());
                chunk.emit(OpCode.LIST_POP);
            }
            case Expr.Dequeue d -> {
                compileExpr(d.list());
                chunk.emit(OpCode.LIST_DEQUEUE);
            }
            case Expr.UnaryStr u -> {
                compileExpr(u.target());
                chunk.emit(switch (u.op()) {
                    case UPPERCASE -> OpCode.STR_UPPER;
                    case LOWERCASE -> OpCode.STR_LOWER;
                    case TRIM -> OpCode.STR_TRIM;
                });
            }
            case Expr.UnaryMath m -> {
                compileExpr(m.target());
                chunk.emit(switch (m.op()) {
                    case SQRT -> OpCode.MATH_SQRT;
                    case ABS -> OpCode.MATH_ABS;
                    case ROUND -> OpCode.MATH_ROUND;
                    case FLOOR -> OpCode.MATH_FLOOR;
                    case CEIL -> OpCode.MATH_CEIL;
                });
            }
            case Expr.Substring s -> {
                compileExpr(s.target());
                compileExpr(s.start());
                compileExpr(s.end());
                chunk.emit(OpCode.STR_SUB);
            }
            case Expr.Replace r -> {
                compileExpr(r.target());
                compileExpr(r.oldStr());
                compileExpr(r.newStr());
                chunk.emit(OpCode.STR_REPLACE);
            }
            case Expr.Find f -> {
                compileExpr(f.haystack());
                compileExpr(f.needle());
                chunk.emit(OpCode.FIND);
            }
            case Expr.RandomBetween rb -> {
                compileExpr(rb.min());
                compileExpr(rb.max());
                chunk.emit(OpCode.RANDOM_BETWEEN);
            }
            case Expr.CurrentDateTime dt -> chunk.emit(dt.isDate() ? OpCode.CURRENT_DATE : OpCode.CURRENT_TIME);
            case Expr.Split sp -> {
                compileExpr(sp.target());
                compileExpr(sp.delim());
                chunk.emit(OpCode.STR_SPLIT);
            }
            case Expr.Join j -> {
                compileExpr(j.list());
                compileExpr(j.delim());
                chunk.emit(OpCode.STR_JOIN);
            }
            case Expr.Contains c -> {
                compileExpr(c.haystack());
                compileExpr(c.needle());
                chunk.emit(OpCode.CONTAINS);
            }
            case Expr.Comparison cmp -> {
                compileExpr(cmp.left());
                compileExpr(cmp.right());
                switch (cmp.op()) {
                    case GREATER -> chunk.emit(OpCode.CMP_GT);
                    case LESS -> chunk.emit(OpCode.CMP_LT);
                    case EQUAL -> chunk.emit(OpCode.CMP_EQ);
                    case NOT_EQUAL -> chunk.emit(OpCode.CMP_NEQ);
                    case GREATER_EQUAL -> chunk.emit(OpCode.CMP_GTE);
                    case LESS_EQUAL -> chunk.emit(OpCode.CMP_LTE);
                }
            }
            case Expr.ListLiteral list -> {
                for (Expr el : list.elements()) {
                    compileExpr(el);
                }
                chunk.emit(OpCode.MAKE_LIST, list.elements().size());
            }
            case Expr.Call call -> {
                for (Expr arg : call.arguments()) {
                    compileExpr(arg);
                }
                chunk.emit(OpCode.CALL, call.name());
            }
        }
    }
}
