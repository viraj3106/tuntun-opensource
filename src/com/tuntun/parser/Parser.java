package com.tuntun.parser;

import com.tuntun.ast.Expr;
import com.tuntun.ast.Stmt;
import com.tuntun.lexer.Token;
import com.tuntun.lexer.TokenType;

import java.util.ArrayList;
import java.util.List;

public class Parser {
    private final List<Token> tokens;
    private int current = 0;

    public Parser(List<Token> tokens) {
        this.tokens = tokens;
    }

    public List<Stmt> parseProgram() {
        skipNewlines();
        consume(TokenType.START, "Program must begin with 'start'.");
        skipNewlines();

        List<Stmt> statements = new ArrayList<>();
        while (!check(TokenType.END) && !isAtEnd()) {
            statements.add(statement());
            skipNewlines();
        }

        consume(TokenType.END, "Program must finish with 'end'.");
        skipNewlines();
        if (!isAtEnd()) {
            throw error(peek(), "Unexpected code after 'end'.");
        }
        return statements;
    }

    private Stmt statement() {
        if (match(TokenType.SET)) return setStatement();
        if (match(TokenType.PRINT)) return printStatement();
        if (match(TokenType.FIX)) return fixWordStatement();
        if (match(TokenType.IF)) return ifStatement();
        if (match(TokenType.REPEAT)) return repeatStatement();
        if (match(TokenType.WHILE)) return whileStatement();
        if (match(TokenType.BREAK)) return new Stmt.Break(previous().line(), previous().column());
        if (match(TokenType.CONTINUE)) return new Stmt.Continue(previous().line(), previous().column());
        if (match(TokenType.FOR)) return forEachStatement();
        if (match(TokenType.DEFINE)) return defineStatement();
        if (match(TokenType.RETURN)) return returnStatement();
        if (match(TokenType.ASK)) return askStatement();
        if (match(TokenType.CONVERT)) return convertStatement();
        if (match(TokenType.READ)) return readFileStatement();
        if (match(TokenType.WRITE)) return writeFileStatement();
        if (match(TokenType.APPEND)) return appendStatement();
        if (match(TokenType.PREPEND)) return prependStatement();
        if (match(TokenType.PUT)) return putStatement();
        if (match(TokenType.SORT)) return new Stmt.Sort(primary(), previous().line(), previous().column());
        if (match(TokenType.REVERSE)) return new Stmt.Reverse(primary(), previous().line(), previous().column());
        if (match(TokenType.DRAW)) return drawStatement();
        if (match(TokenType.WAIT)) return waitStatement();
        if (match(TokenType.FETCH)) return fetchStatement();
        if (match(TokenType.POST)) return postStatement();
        if (match(TokenType.TRY)) return tryCatchStatement();
        if (match(TokenType.LBRACE)) return block();

        if (check(TokenType.IDENTIFIER) || check(TokenType.A)) {
            Token tok = peek();
            Expr expr = expression();
            return new Stmt.ExprStmt(expr, tok.line(), tok.column());
        }

        throw error(peek(), "Expected a statement (e.g., 'set', 'print', 'fix', 'if', 'repeat', 'for', 'define').");
    }

    private Token consumeVarName(String message) {
        if (check(TokenType.IDENTIFIER) || check(TokenType.A) || check(TokenType.ITEM) || check(TokenType.SQUARE)) {
            return advance();
        }
        throw error(peek(), message);
    }

    private Stmt setStatement() {
        Token setTok = previous();
        if (match(TokenType.COLOR)) {
            consume(TokenType.TO, "Expected 'to' after 'set color'.");
            return new Stmt.SetColor(expression(), setTok.line(), setTok.column());
        }
        if (match(TokenType.ITEM)) {
            Expr index = expression();
            consume(TokenType.OF, "Expected 'of' after item index.");
            Expr list = primary();
            consume(TokenType.TO, "Expected 'to' before new item value.");
            Expr value = expression();
            return new Stmt.SetItem(index, list, value, setTok.line(), setTok.column());
        }
        Token name = consumeVarName("Expected variable name after 'set'.");
        consume(TokenType.TO, "Expected 'to' after variable name.");
        Expr value = expression();
        return new Stmt.Set(name.lexeme(), value, setTok.line(), setTok.column());
    }

    private Stmt printStatement() {
        Token printTok = previous();
        Expr value = expression();
        return new Stmt.Print(value, printTok.line(), printTok.column());
    }

    private Stmt fixWordStatement() {
        Token fixTok = previous();
        match(TokenType.A); // optional 'a'
        consume(TokenType.WORD, "Expected 'word' after 'fix'.");
        Expr text = expression();
        consume(TokenType.AT, "Expected 'at' after word text.");

        boolean hasParens = match(TokenType.LPAREN);
        Expr x = expression();
        consume(TokenType.COMMA, "Expected ',' between x and y coordinates.");
        Expr y = expression();
        if (hasParens) {
            consume(TokenType.RPAREN, "Expected ')' after coordinates.");
        }
        return new Stmt.FixWord(text, x, y, fixTok.line(), fixTok.column());
    }

    private Stmt ifStatement() {
        Token ifTok = previous();
        Expr condition = expression();
        skipNewlines();
        consume(TokenType.LBRACE, "Expected '{' after if condition.");
        Stmt.Block thenBranch = block();
        skipNewlines();

        Stmt.Block elseBranch = null;
        if (match(TokenType.ELSE)) {
            skipNewlines();
            if (match(TokenType.IF)) {
                Stmt elif = ifStatement();
                elseBranch = new Stmt.Block(List.of(elif));
            } else {
                consume(TokenType.LBRACE, "Expected '{' after 'else'.");
                elseBranch = block();
            }
        }
        return new Stmt.If(condition, thenBranch, elseBranch, ifTok.line(), ifTok.column());
    }

    private Stmt repeatStatement() {
        Token repTok = previous();
        Expr count = expression();
        consume(TokenType.TIMES, "Expected 'times' after repeat count.");
        skipNewlines();
        consume(TokenType.LBRACE, "Expected '{' after 'times'.");
        Stmt.Block body = block();
        return new Stmt.Repeat(count, body, repTok.line(), repTok.column());
    }

    private Stmt whileStatement() {
        Token tok = previous();
        Expr condition = expression();
        skipNewlines();
        consume(TokenType.LBRACE, "Expected '{' after while condition.");
        Stmt.Block body = block();
        return new Stmt.While(condition, body, tok.line(), tok.column());
    }

    private Stmt appendStatement() {
        Token tok = previous();
        Expr value = expression();
        consume(TokenType.TO, "Expected 'to' after value in 'append'.");
        Expr list = primary();
        return new Stmt.Append(value, list, tok.line(), tok.column());
    }

    private Stmt prependStatement() {
        Token tok = previous();
        Expr value = expression();
        consume(TokenType.TO, "Expected 'to' after value in 'prepend'.");
        Expr list = primary();
        return new Stmt.Prepend(value, list, tok.line(), tok.column());
    }

    private Stmt putStatement() {
        Token tok = previous();
        Expr key = expression();
        consume(TokenType.AS, "Expected 'as' after key in 'put'.");
        Expr value = expression();
        consume(TokenType.IN, "Expected 'in' after value in 'put'.");
        Expr map = primary();
        return new Stmt.Put(key, value, map, tok.line(), tok.column());
    }

    private Stmt drawStatement() {
        Token tok = previous();
        if (match(TokenType.CIRCLE)) {
            consume(TokenType.AT, "Expected 'at' after 'draw circle'.");
            Expr x = expression();
            consume(TokenType.COMMA, "Expected ',' between x and y.");
            Expr y = expression();
            consume(TokenType.SIZE, "Expected 'size' after coordinates.");
            Expr size = expression();
            return new Stmt.DrawCircle(x, y, size, tok.line(), tok.column());
        }
        if (match(TokenType.BOX)) {
            consume(TokenType.AT, "Expected 'at' after 'draw box'.");
            Expr x = expression();
            consume(TokenType.COMMA, "Expected ',' between x and y.");
            Expr y = expression();
            consume(TokenType.SIZE, "Expected 'size' after coordinates.");
            Expr w = expression();
            consume(TokenType.COMMA, "Expected ',' between width and height.");
            Expr h = expression();
            return new Stmt.DrawBox(x, y, w, h, tok.line(), tok.column());
        }
        throw error(peek(), "Expected 'circle' or 'box' after 'draw'.");
    }

    private Stmt waitStatement() {
        Token tok = previous();
        Expr sec = expression();
        consume(TokenType.SECONDS, "Expected 'seconds' after wait duration.");
        return new Stmt.Wait(sec, tok.line(), tok.column());
    }

    private Stmt fetchStatement() {
        Token tok = previous();
        Expr url = expression();
        consume(TokenType.INTO, "Expected 'into' after URL in 'fetch'.");
        Token varName = consumeVarName("Expected variable name after 'into'.");
        return new Stmt.Fetch(url, varName.lexeme(), tok.line(), tok.column());
    }

    private Stmt postStatement() {
        Token tok = previous();
        Expr body = expression();
        consume(TokenType.TO, "Expected 'to' after body in 'post'.");
        Expr url = expression();
        consume(TokenType.INTO, "Expected 'into' after URL in 'post'.");
        Token varName = consumeVarName("Expected variable name after 'into'.");
        return new Stmt.Post(body, url, varName.lexeme(), tok.line(), tok.column());
    }

    private Stmt tryCatchStatement() {
        Token tok = previous();
        skipNewlines();
        consume(TokenType.LBRACE, "Expected '{' after 'try'.");
        Stmt.Block tryBlock = block();
        skipNewlines();
        consume(TokenType.CATCH, "Expected 'catch' after try block.");
        Token errVar = consumeVarName("Expected error variable name after 'catch'.");
        skipNewlines();
        consume(TokenType.LBRACE, "Expected '{' after catch variable.");
        Stmt.Block catchBlock = block();
        return new Stmt.TryCatch(tryBlock, errVar.lexeme(), catchBlock, tok.line(), tok.column());
    }

    private Stmt forEachStatement() {
        Token forTok = previous();
        consume(TokenType.EACH, "Expected 'each' after 'for'.");
        Token varName = consumeVarName("Expected loop variable name after 'each'.");
        consume(TokenType.IN, "Expected 'in' after loop variable.");
        Expr iterable = expression();
        skipNewlines();
        consume(TokenType.LBRACE, "Expected '{' after iterable.");
        Stmt.Block body = block();
        return new Stmt.ForEach(varName.lexeme(), iterable, body, forTok.line(), forTok.column());
    }

    private Stmt defineStatement() {
        Token defTok = previous();
        Token name = consumeVarName("Expected function name after 'define'.");
        consume(TokenType.LPAREN, "Expected '(' after function name.");
        List<String> params = new ArrayList<>();
        if (!check(TokenType.RPAREN)) {
            do {
                params.add(consumeVarName("Expected parameter name.").lexeme());
            } while (match(TokenType.COMMA));
        }
        consume(TokenType.RPAREN, "Expected ')' after parameters.");
        skipNewlines();
        consume(TokenType.LBRACE, "Expected '{' before function body.");
        Stmt.Block body = block();
        return new Stmt.Define(name.lexeme(), params, body, defTok.line(), defTok.column());
    }

    private Stmt returnStatement() {
        Token retTok = previous();
        Expr value = null;
        if (!check(TokenType.NEWLINE) && !check(TokenType.RBRACE) && !isAtEnd()) {
            value = expression();
        }
        return new Stmt.Return(value, retTok.line(), retTok.column());
    }

    private Stmt askStatement() {
        Token tok = previous();
        String targetType = "string";
        if (match(TokenType.INTEGER)) targetType = "integer";
        else if (match(TokenType.DECIMAL)) targetType = "decimal";
        else if (match(TokenType.TEXT)) targetType = "string";
        Expr prompt = expression();
        consume(TokenType.INTO, "Expected 'into' after ask prompt.");
        Token varName = consumeVarName("Expected variable name after 'into'.");
        return new Stmt.Ask(prompt, varName.lexeme(), targetType, tok.line(), tok.column());
    }

    private Stmt convertStatement() {
        Token tok = previous();
        Token varName = consumeVarName("Expected variable name after 'convert'.");
        consume(TokenType.TO, "Expected 'to' after variable name.");
        String targetType;
        if (match(TokenType.INTEGER)) targetType = "integer";
        else if (match(TokenType.DECIMAL)) targetType = "decimal";
        else if (match(TokenType.TEXT)) targetType = "string";
        else if (check(TokenType.IDENTIFIER) && peek().lexeme().equals("string")) { advance(); targetType = "string"; }
        else if (check(TokenType.IDENTIFIER) && peek().lexeme().equals("boolean")) { advance(); targetType = "boolean"; }
        else throw error(peek(), "Expected target type (integer, decimal, string, boolean).");
        return new Stmt.Convert(varName.lexeme(), targetType, tok.line(), tok.column());
    }

    private Stmt readFileStatement() {
        Token tok = previous();
        consume(TokenType.FILE, "Expected 'file' after 'read'.");
        Expr path = expression();
        consume(TokenType.INTO, "Expected 'into' after file path.");
        Token varName = consumeVarName("Expected variable name after 'into'.");
        return new Stmt.ReadFile(path, varName.lexeme(), tok.line(), tok.column());
    }

    private Stmt writeFileStatement() {
        Token tok = previous();
        Expr content = expression();
        consume(TokenType.TO, "Expected 'to' after content.");
        consume(TokenType.FILE, "Expected 'file' after 'to'.");
        Expr path = expression();
        return new Stmt.WriteFile(content, path, tok.line(), tok.column());
    }

    private Stmt.Block block() {
        skipNewlines();
        List<Stmt> statements = new ArrayList<>();
        while (!check(TokenType.RBRACE) && !isAtEnd()) {
            statements.add(statement());
            skipNewlines();
        }
        consume(TokenType.RBRACE, "Expected '}' to close block.");
        return new Stmt.Block(statements);
    }

    private Expr expression() {
        return logicalOr();
    }

    private Expr logicalOr() {
        Expr left = logicalAnd();
        while (match(TokenType.OR)) {
            Token op = previous();
            Expr right = logicalAnd();
            left = new Expr.Logical(Expr.LogicalOp.OR, left, right, op.line(), op.column());
        }
        return left;
    }

    private Expr logicalAnd() {
        Expr left = comparison();
        while (match(TokenType.AND)) {
            Token op = previous();
            Expr right = comparison();
            left = new Expr.Logical(Expr.LogicalOp.AND, left, right, op.line(), op.column());
        }
        return left;
    }

    private Expr comparison() {
        if (match(TokenType.NOT)) {
            Token op = previous();
            return new Expr.Not(comparison(), op.line(), op.column());
        }
        Expr left = arithmetic();
        if (match(TokenType.IS)) {
            Token isTok = previous();
            Expr.CompareOp op;
            if (match(TokenType.NOT)) {
                consume(TokenType.EQUAL, "Expected 'equal' after 'is not'.");
                consume(TokenType.TO, "Expected 'to' after 'equal'.");
                op = Expr.CompareOp.NOT_EQUAL;
            } else if (match(TokenType.GREATER)) {
                consume(TokenType.THAN, "Expected 'than' after 'greater'.");
                if (match(TokenType.OR)) {
                    consume(TokenType.EQUAL, "Expected 'equal' after 'or'.");
                    consume(TokenType.TO, "Expected 'to' after 'equal'.");
                    op = Expr.CompareOp.GREATER_EQUAL;
                } else {
                    op = Expr.CompareOp.GREATER;
                }
            } else if (match(TokenType.LESS)) {
                consume(TokenType.THAN, "Expected 'than' after 'less'.");
                if (match(TokenType.OR)) {
                    consume(TokenType.EQUAL, "Expected 'equal' after 'or'.");
                    consume(TokenType.TO, "Expected 'to' after 'equal'.");
                    op = Expr.CompareOp.LESS_EQUAL;
                } else {
                    op = Expr.CompareOp.LESS;
                }
            } else if (match(TokenType.EQUAL)) {
                consume(TokenType.TO, "Expected 'to' after 'equal'.");
                op = Expr.CompareOp.EQUAL;
            } else {
                throw error(peek(), "Expected comparison after 'is'.");
            }
            Expr right = arithmetic();
            return new Expr.Comparison(op, left, right, isTok.line(), isTok.column());
        }
        return left;
    }

    private Expr arithmetic() {
        if (match(TokenType.ADD)) {
            Token op = previous();
            Expr left = arithmetic();
            consume(TokenType.AND, "Expected 'and' in 'add <x> and <y>'.");
            Expr right = arithmetic();
            return new Expr.Binary(Expr.BinaryOp.ADD, left, right, op.line(), op.column());
        }
        if (match(TokenType.SUBTRACT)) {
            Token op = previous();
            Expr amount = arithmetic();
            consume(TokenType.FROM, "Expected 'from' in 'subtract <x> from <y>'.");
            Expr target = arithmetic();
            // subtract A from B => B - A
            return new Expr.Binary(Expr.BinaryOp.SUBTRACT, target, amount, op.line(), op.column());
        }
        if (match(TokenType.MULTIPLY)) {
            Token op = previous();
            Expr left = arithmetic();
            consume(TokenType.BY, "Expected 'by' in 'multiply <x> by <y>'.");
            Expr right = arithmetic();
            return new Expr.Binary(Expr.BinaryOp.MULTIPLY, left, right, op.line(), op.column());
        }
        if (match(TokenType.DIVIDE)) {
            Token op = previous();
            Expr left = arithmetic();
            consume(TokenType.BY, "Expected 'by' in 'divide <x> by <y>'.");
            Expr right = arithmetic();
            return new Expr.Binary(Expr.BinaryOp.DIVIDE, left, right, op.line(), op.column());
        }
        if (match(TokenType.REMAINDER)) {
            Token op = previous();
            consume(TokenType.OF, "Expected 'of' after 'remainder'.");
            Expr left = arithmetic();
            consume(TokenType.DIVIDED, "Expected 'divided' in 'remainder of <x> divided by <y>'.");
            consume(TokenType.BY, "Expected 'by' after 'divided'.");
            Expr right = arithmetic();
            return new Expr.Binary(Expr.BinaryOp.MOD, left, right, op.line(), op.column());
        }
        if (match(TokenType.POWER)) {
            Token op = previous();
            Expr left = arithmetic();
            consume(TokenType.TO, "Expected 'to' in 'power <x> to <y>'.");
            Expr right = arithmetic();
            return new Expr.Binary(Expr.BinaryOp.POWER, left, right, op.line(), op.column());
        }
        if (match(TokenType.MINIMUM)) {
            Token op = previous();
            consume(TokenType.OF, "Expected 'of' after 'minimum'.");
            Expr left = arithmetic();
            consume(TokenType.AND, "Expected 'and' in 'minimum of <x> and <y>'.");
            Expr right = arithmetic();
            return new Expr.Binary(Expr.BinaryOp.MIN, left, right, op.line(), op.column());
        }
        if (match(TokenType.MAXIMUM)) {
            Token op = previous();
            consume(TokenType.OF, "Expected 'of' after 'maximum'.");
            Expr left = arithmetic();
            consume(TokenType.AND, "Expected 'and' in 'maximum of <x> and <y>'.");
            Expr right = arithmetic();
            return new Expr.Binary(Expr.BinaryOp.MAX, left, right, op.line(), op.column());
        }
        if (check(TokenType.SQUARE) && current + 1 < tokens.size() && tokens.get(current + 1).type() == TokenType.ROOT) {
            Token op = advance();
            advance(); // root
            consume(TokenType.OF, "Expected 'of' after 'square root'.");
            return new Expr.UnaryMath(Expr.MathOp.SQRT, primary(), op.line(), op.column());
        }
        if (match(TokenType.ABSOLUTE)) {
            Token op = previous();
            consume(TokenType.OF, "Expected 'of' after 'absolute'.");
            return new Expr.UnaryMath(Expr.MathOp.ABS, primary(), op.line(), op.column());
        }
        if (match(TokenType.ROUND)) {
            Token op = previous();
            return new Expr.UnaryMath(Expr.MathOp.ROUND, primary(), op.line(), op.column());
        }
        if (match(TokenType.FLOOR)) {
            Token op = previous();
            consume(TokenType.OF, "Expected 'of' after 'floor'.");
            return new Expr.UnaryMath(Expr.MathOp.FLOOR, primary(), op.line(), op.column());
        }
        if (match(TokenType.CEILING)) {
            Token op = previous();
            consume(TokenType.OF, "Expected 'of' after 'ceiling'.");
            return new Expr.UnaryMath(Expr.MathOp.CEIL, primary(), op.line(), op.column());
        }
        return primary();
    }

    private Expr primary() {
        if (match(TokenType.NUMBER, TokenType.STRING, TokenType.BOOLEAN)) {
            Token t = previous();
            return new Expr.Literal(t.literal(), t.line(), t.column());
        }
        if (match(TokenType.IDENTIFIER, TokenType.A, TokenType.ITEM, TokenType.SQUARE)) {
            Token t = previous();
            if (match(TokenType.LPAREN)) {
                List<Expr> args = new ArrayList<>();
                if (!check(TokenType.RPAREN)) {
                    do {
                        args.add(expression());
                    } while (match(TokenType.COMMA));
                }
                consume(TokenType.RPAREN, "Expected ')' after arguments.");
                return new Expr.Call(t.lexeme(), args, t.line(), t.column());
            }
            return new Expr.Variable(t.lexeme(), t.line(), t.column());
        }
        if (match(TokenType.GET)) {
            Token t = previous();
            if (match(TokenType.ITEM)) {
                Expr index = expression();
                consume(TokenType.FROM, "Expected 'from' after item index.");
                Expr target = primary();
                return new Expr.GetItem(index, target, t.line(), t.column());
            }
            Expr key = expression();
            consume(TokenType.FROM, "Expected 'from' after key in 'get'.");
            Expr map = primary();
            return new Expr.MapGet(key, map, t.line(), t.column());
        }
        if (match(TokenType.HAS)) {
            Token t = previous();
            Expr key = expression();
            consume(TokenType.IN, "Expected 'in' after key in 'has'.");
            Expr map = primary();
            return new Expr.MapHas(key, map, t.line(), t.column());
        }
        if (match(TokenType.POP)) {
            Token t = previous();
            consume(TokenType.FROM, "Expected 'from' after 'pop'.");
            return new Expr.Pop(primary(), t.line(), t.column());
        }
        if (match(TokenType.DEQUEUE)) {
            Token t = previous();
            consume(TokenType.FROM, "Expected 'from' after 'dequeue'.");
            return new Expr.Dequeue(primary(), t.line(), t.column());
        }
        if (match(TokenType.UPPERCASE)) {
            Token t = previous();
            return new Expr.UnaryStr(Expr.StrOp.UPPERCASE, primary(), t.line(), t.column());
        }
        if (match(TokenType.LOWERCASE)) {
            Token t = previous();
            return new Expr.UnaryStr(Expr.StrOp.LOWERCASE, primary(), t.line(), t.column());
        }
        if (match(TokenType.TRIM)) {
            Token t = previous();
            return new Expr.UnaryStr(Expr.StrOp.TRIM, primary(), t.line(), t.column());
        }
        if (match(TokenType.SUBSTRING)) {
            Token t = previous();
            consume(TokenType.OF, "Expected 'of' after 'substring'.");
            Expr target = primary();
            consume(TokenType.FROM, "Expected 'from' in 'substring of <str> from <a> to <b>'.");
            Expr start = arithmetic();
            consume(TokenType.TO, "Expected 'to' in 'substring of <str> from <a> to <b>'.");
            Expr end = arithmetic();
            return new Expr.Substring(target, start, end, t.line(), t.column());
        }
        if (match(TokenType.REPLACE)) {
            Token t = previous();
            Expr oldStr = primary();
            consume(TokenType.WITH, "Expected 'with' in 'replace <old> with <new> in <str>'.");
            Expr newStr = primary();
            consume(TokenType.IN, "Expected 'in' in 'replace <old> with <new> in <str>'.");
            Expr target = primary();
            return new Expr.Replace(oldStr, newStr, target, t.line(), t.column());
        }
        if (match(TokenType.FIND)) {
            Token t = previous();
            Expr needle = primary();
            consume(TokenType.IN, "Expected 'in' in 'find <x> in <y>'.");
            Expr haystack = primary();
            return new Expr.Find(needle, haystack, t.line(), t.column());
        }
        if (match(TokenType.RANDOM)) {
            Token t = previous();
            consume(TokenType.BETWEEN, "Expected 'between' after 'random'.");
            Expr min = arithmetic();
            consume(TokenType.AND, "Expected 'and' in 'random between <min> and <max>'.");
            Expr max = arithmetic();
            return new Expr.RandomBetween(min, max, t.line(), t.column());
        }
        if (match(TokenType.CURRENT)) {
            Token t = previous();
            if (match(TokenType.DATE)) return new Expr.CurrentDateTime(true, t.line(), t.column());
            if (match(TokenType.TIME)) return new Expr.CurrentDateTime(false, t.line(), t.column());
            throw error(peek(), "Expected 'date' or 'time' after 'current'.");
        }
        if (match(TokenType.SPLIT)) {
            Token t = previous();
            Expr target = primary();
            consume(TokenType.BY, "Expected 'by' in 'split <str> by <delim>'.");
            Expr delim = primary();
            return new Expr.Split(target, delim, t.line(), t.column());
        }
        if (match(TokenType.JOIN)) {
            Token t = previous();
            Expr list = primary();
            consume(TokenType.WITH, "Expected 'with' in 'join <list> with <delim>'.");
            Expr delim = primary();
            return new Expr.Join(list, delim, t.line(), t.column());
        }
        if (match(TokenType.CONTAINS)) {
            Token t = previous();
            Expr needle = primary();
            consume(TokenType.IN, "Expected 'in' in 'contains <x> in <y>'.");
            Expr haystack = primary();
            return new Expr.Contains(needle, haystack, t.line(), t.column());
        }
        if (match(TokenType.LBRACE)) {
            Token t = previous();
            consume(TokenType.RBRACE, "Expected '}' for empty map '{}'.");
            return new Expr.MapLiteral(t.line(), t.column());
        }
        if (match(TokenType.LENGTH)) {
            Token t = previous();
            consume(TokenType.OF, "Expected 'of' after 'length'.");
            Expr target = primary();
            return new Expr.LengthOf(target, t.line(), t.column());
        }
        if (match(TokenType.LBRACKET)) {
            Token t = previous();
            List<Expr> elements = new ArrayList<>();
            if (!check(TokenType.RBRACKET)) {
                do {
                    elements.add(expression());
                } while (match(TokenType.COMMA));
            }
            consume(TokenType.RBRACKET, "Expected ']' after list elements.");
            return new Expr.ListLiteral(elements, t.line(), t.column());
        }
        if (match(TokenType.LPAREN)) {
            Expr expr = expression();
            consume(TokenType.RPAREN, "Expected ')' after expression.");
            return expr;
        }
        throw error(peek(), "Expected expression.");
    }

    private void skipNewlines() {
        while (match(TokenType.NEWLINE)) {
            // skip
        }
    }

    private boolean match(TokenType... types) {
        for (TokenType type : types) {
            if (check(type)) {
                advance();
                return true;
            }
        }
        return false;
    }

    private Token consume(TokenType type, String message) {
        if (check(type)) return advance();
        throw error(peek(), message);
    }

    private boolean check(TokenType type) {
        if (isAtEnd()) return false;
        return peek().type() == type;
    }

    private Token advance() {
        if (!isAtEnd()) current++;
        return previous();
    }

    private boolean isAtEnd() {
        return peek().type() == TokenType.EOF;
    }

    private Token peek() {
        return tokens.get(current);
    }

    private Token previous() {
        return tokens.get(current - 1);
    }

    private RuntimeException error(Token token, String message) {
        return new RuntimeException(String.format("Parse Error at %d:%d (near '%s'): %s",
            token.line(), token.column(), token.lexeme(), message));
    }
}
