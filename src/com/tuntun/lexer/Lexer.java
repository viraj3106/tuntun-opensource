package com.tuntun.lexer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Lexer {
    private static final Map<String, TokenType> KEYWORDS = new HashMap<>();

    static {
        KEYWORDS.put("start", TokenType.START);
        KEYWORDS.put("end", TokenType.END);
        KEYWORDS.put("set", TokenType.SET);
        KEYWORDS.put("to", TokenType.TO);
        KEYWORDS.put("print", TokenType.PRINT);
        KEYWORDS.put("fix", TokenType.FIX);
        KEYWORDS.put("a", TokenType.A);
        KEYWORDS.put("word", TokenType.WORD);
        KEYWORDS.put("at", TokenType.AT);
        KEYWORDS.put("ask", TokenType.ASK);
        KEYWORDS.put("into", TokenType.INTO);
        KEYWORDS.put("read", TokenType.READ);
        KEYWORDS.put("write", TokenType.WRITE);
        KEYWORDS.put("file", TokenType.FILE);
        KEYWORDS.put("add", TokenType.ADD);
        KEYWORDS.put("and", TokenType.AND);
        KEYWORDS.put("subtract", TokenType.SUBTRACT);
        KEYWORDS.put("from", TokenType.FROM);
        KEYWORDS.put("multiply", TokenType.MULTIPLY);
        KEYWORDS.put("by", TokenType.BY);
        KEYWORDS.put("divide", TokenType.DIVIDE);
        KEYWORDS.put("remainder", TokenType.REMAINDER);
        KEYWORDS.put("of", TokenType.OF);
        KEYWORDS.put("divided", TokenType.DIVIDED);
        KEYWORDS.put("power", TokenType.POWER);
        KEYWORDS.put("square", TokenType.SQUARE);
        KEYWORDS.put("root", TokenType.ROOT);
        KEYWORDS.put("absolute", TokenType.ABSOLUTE);
        KEYWORDS.put("round", TokenType.ROUND);
        KEYWORDS.put("floor", TokenType.FLOOR);
        KEYWORDS.put("ceiling", TokenType.CEILING);
        KEYWORDS.put("minimum", TokenType.MINIMUM);
        KEYWORDS.put("maximum", TokenType.MAXIMUM);
        KEYWORDS.put("trim", TokenType.TRIM);
        KEYWORDS.put("substring", TokenType.SUBSTRING);
        KEYWORDS.put("replace", TokenType.REPLACE);
        KEYWORDS.put("find", TokenType.FIND);
        KEYWORDS.put("if", TokenType.IF);
        KEYWORDS.put("else", TokenType.ELSE);
        KEYWORDS.put("is", TokenType.IS);
        KEYWORDS.put("greater", TokenType.GREATER);
        KEYWORDS.put("less", TokenType.LESS);
        KEYWORDS.put("equal", TokenType.EQUAL);
        KEYWORDS.put("than", TokenType.THAN);
        KEYWORDS.put("or", TokenType.OR);
        KEYWORDS.put("not", TokenType.NOT);
        KEYWORDS.put("repeat", TokenType.REPEAT);
        KEYWORDS.put("times", TokenType.TIMES);
        KEYWORDS.put("while", TokenType.WHILE);
        KEYWORDS.put("break", TokenType.BREAK);
        KEYWORDS.put("continue", TokenType.CONTINUE);
        KEYWORDS.put("for", TokenType.FOR);
        KEYWORDS.put("each", TokenType.EACH);
        KEYWORDS.put("in", TokenType.IN);
        KEYWORDS.put("append", TokenType.APPEND);
        KEYWORDS.put("prepend", TokenType.PREPEND);
        KEYWORDS.put("pop", TokenType.POP);
        KEYWORDS.put("dequeue", TokenType.DEQUEUE);
        KEYWORDS.put("get", TokenType.GET);
        KEYWORDS.put("item", TokenType.ITEM);
        KEYWORDS.put("length", TokenType.LENGTH);
        KEYWORDS.put("put", TokenType.PUT);
        KEYWORDS.put("as", TokenType.AS);
        KEYWORDS.put("has", TokenType.HAS);
        KEYWORDS.put("sort", TokenType.SORT);
        KEYWORDS.put("reverse", TokenType.REVERSE);
        KEYWORDS.put("uppercase", TokenType.UPPERCASE);
        KEYWORDS.put("lowercase", TokenType.LOWERCASE);
        KEYWORDS.put("split", TokenType.SPLIT);
        KEYWORDS.put("join", TokenType.JOIN);
        KEYWORDS.put("with", TokenType.WITH);
        KEYWORDS.put("contains", TokenType.CONTAINS);
        KEYWORDS.put("convert", TokenType.CONVERT);
        KEYWORDS.put("integer", TokenType.INTEGER);
        KEYWORDS.put("decimal", TokenType.DECIMAL);
        KEYWORDS.put("text", TokenType.TEXT);
        KEYWORDS.put("type", TokenType.TYPE);
        KEYWORDS.put("draw", TokenType.DRAW);
        KEYWORDS.put("circle", TokenType.CIRCLE);
        KEYWORDS.put("box", TokenType.BOX);
        KEYWORDS.put("size", TokenType.SIZE);
        KEYWORDS.put("color", TokenType.COLOR);
        KEYWORDS.put("wait", TokenType.WAIT);
        KEYWORDS.put("seconds", TokenType.SECONDS);
        KEYWORDS.put("fetch", TokenType.FETCH);
        KEYWORDS.put("post", TokenType.POST);
        KEYWORDS.put("try", TokenType.TRY);
        KEYWORDS.put("catch", TokenType.CATCH);
        KEYWORDS.put("random", TokenType.RANDOM);
        KEYWORDS.put("between", TokenType.BETWEEN);
        KEYWORDS.put("current", TokenType.CURRENT);
        KEYWORDS.put("date", TokenType.DATE);
        KEYWORDS.put("time", TokenType.TIME);
        KEYWORDS.put("define", TokenType.DEFINE);
        KEYWORDS.put("return", TokenType.RETURN);
        KEYWORDS.put("true", TokenType.BOOLEAN);
        KEYWORDS.put("false", TokenType.BOOLEAN);
    }

    private final String source;
    private final List<Token> tokens = new ArrayList<>();
    private int start = 0;
    private int current = 0;
    private int line = 1;
    private int column = 1;
    private int tokenStartColumn = 1;

    public Lexer(String source) {
        this.source = source;
    }

    public List<Token> tokenize() {
        while (!isAtEnd()) {
            start = current;
            tokenStartColumn = column;
            scanToken();
        }
        tokens.add(new Token(TokenType.EOF, "", null, line, column));
        return tokens;
    }

    private void scanToken() {
        char c = advance();
        switch (c) {
            case ' ', '\r', '\t' -> { /* ignore whitespace */ }
            case '\n' -> {
                addToken(TokenType.NEWLINE, "\\n");
                line++;
                column = 1;
            }
            case '{' -> addToken(TokenType.LBRACE);
            case '}' -> addToken(TokenType.RBRACE);
            case '(' -> addToken(TokenType.LPAREN);
            case ')' -> addToken(TokenType.RPAREN);
            case '[' -> addToken(TokenType.LBRACKET);
            case ']' -> addToken(TokenType.RBRACKET);
            case ',' -> addToken(TokenType.COMMA);
            case '#' -> skipLineComment();
            case '/' -> {
                if (match('/')) {
                    skipLineComment();
                } else {
                    throw error("Unexpected character '/'");
                }
            }
            case '"' -> scanString();
            case '-' -> {
                if (isDigit(peek())) {
                    scanNumber();
                } else {
                    throw error("Unexpected character '-'");
                }
            }
            default -> {
                if (isDigit(c)) {
                    scanNumber();
                } else if (isAlpha(c)) {
                    scanIdentifier();
                } else {
                    throw error("Unexpected character '" + c + "'");
                }
            }
        }
    }

    private void skipLineComment() {
        while (peek() != '\n' && !isAtEnd()) {
            advance();
        }
    }

    private void scanString() {
        StringBuilder sb = new StringBuilder();
        while (peek() != '"' && !isAtEnd()) {
            if (peek() == '\n') {
                line++;
                column = 0;
            }
            if (peek() == '\\') {
                advance();
                if (isAtEnd()) break;
                char escaped = advance();
                switch (escaped) {
                    case 'n' -> sb.append('\n');
                    case 't' -> sb.append('\t');
                    case '"' -> sb.append('"');
                    case '\\' -> sb.append('\\');
                    default -> sb.append(escaped);
                }
            } else {
                sb.append(advance());
            }
        }

        if (isAtEnd()) {
            throw error("Unterminated string.");
        }

        advance(); // closing "
        addToken(TokenType.STRING, sb.toString());
    }

    private void scanNumber() {
        while (isDigit(peek())) {
            advance();
        }
        if (peek() == '.' && isDigit(peekNext())) {
            advance(); // consume '.'
            while (isDigit(peek())) {
                advance();
            }
            double value = Double.parseDouble(source.substring(start, current));
            addToken(TokenType.NUMBER, value);
        } else {
            int value = Integer.parseInt(source.substring(start, current));
            addToken(TokenType.NUMBER, value);
        }
    }

    private void scanIdentifier() {
        while (isAlphaNumeric(peek())) {
            advance();
        }
        String text = source.substring(start, current);
        TokenType type = KEYWORDS.getOrDefault(text, TokenType.IDENTIFIER);
        if (type == TokenType.BOOLEAN) {
            addToken(type, Boolean.parseBoolean(text));
        } else {
            addToken(type);
        }
    }

    private boolean isAtEnd() {
        return current >= source.length();
    }

    private char advance() {
        column++;
        return source.charAt(current++);
    }

    private boolean match(char expected) {
        if (isAtEnd() || source.charAt(current) != expected) {
            return false;
        }
        current++;
        column++;
        return true;
    }

    private char peek() {
        return isAtEnd() ? '\0' : source.charAt(current);
    }

    private char peekNext() {
        return (current + 1 >= source.length()) ? '\0' : source.charAt(current + 1);
    }

    private boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }

    private boolean isAlpha(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || c == '_';
    }

    private boolean isAlphaNumeric(char c) {
        return isAlpha(c) || isDigit(c);
    }

    private void addToken(TokenType type) {
        addToken(type, null);
    }

    private void addToken(TokenType type, Object literal) {
        String text = source.substring(start, current);
        tokens.add(new Token(type, text, literal, line, tokenStartColumn));
    }

    private RuntimeException error(String message) {
        return new RuntimeException(String.format("Lexer Error at %d:%d: %s", line, tokenStartColumn, message));
    }
}
