/**
 * Tuntun In-Browser Interpreter for the Tuntun Tutorial Website.
 * Supports core Tuntun syntax plus extended math, string, comparison, and conversion features.
 */
(function (global) {
  "use strict";

  const KEYWORDS = new Set([
    "start", "end", "set", "to", "print", "fix", "a", "word", "at",
    "ask", "into", "integer", "decimal", "text", "string", "boolean", "convert",
    "add", "and", "subtract", "from", "multiply", "by", "divide",
    "remainder", "of", "divided", "power", "square", "root", "absolute",
    "round", "floor", "ceiling", "minimum", "maximum",
    "if", "else", "is", "greater", "less", "equal", "than", "or", "not",
    "repeat", "times", "while", "break", "continue", "for", "each", "in",
    "define", "return", "true", "false",
    "append", "prepend", "pop", "dequeue", "get", "item", "length",
    "put", "as", "has", "sort", "reverse",
    "uppercase", "lowercase", "split", "join", "with", "contains",
    "trim", "substring", "replace", "find"
  ]);

  function tokenize(source) {
    const tokens = [];
    let i = 0;
    let line = 1;
    let col = 1;

    while (i < source.length) {
      const c = source[i];
      if (c === " " || c === "\r" || c === "\t") {
        i++;
        col++;
        continue;
      }
      if (c === "\n") {
        tokens.push({ type: "NEWLINE", lexeme: "\\n", line, col });
        i++;
        line++;
        col = 1;
        continue;
      }
      if (c === "#" || (c === "/" && source[i + 1] === "/")) {
        while (i < source.length && source[i] !== "\n") i++;
        continue;
      }
      if ("{}()[],".includes(c)) {
        tokens.push({ type: c, lexeme: c, line, col });
        i++;
        col++;
        continue;
      }
      if (c === '"') {
        const startCol = col;
        i++;
        col++;
        let str = "";
        while (i < source.length && source[i] !== '"') {
          if (source[i] === "\n") {
            throw new Error(`Lexer Error at ${line}:${startCol}: Unterminated string.`);
          }
          str += source[i++];
          col++;
        }
        if (i >= source.length) {
          throw new Error(`Lexer Error at ${line}:${startCol}: Unterminated string.`);
        }
        i++;
        col++;
        tokens.push({ type: "STRING", lexeme: str, literal: str, line, col: startCol });
        continue;
      }
      if (/[0-9]/.test(c) || (c === "-" && /[0-9]/.test(source[i + 1]))) {
        const startCol = col;
        let num = "";
        if (c === "-") {
          num += "-";
          i++;
          col++;
        }
        while (i < source.length && /[0-9.]/.test(source[i])) {
          num += source[i++];
          col++;
        }
        tokens.push({ type: "NUMBER", lexeme: num, literal: Number(num), line, col: startCol });
        continue;
      }
      if (/[a-zA-Z_]/.test(c)) {
        const startCol = col;
        let id = "";
        while (i < source.length && /[a-zA-Z0-9_]/.test(source[i])) {
          id += source[i++];
          col++;
        }
        if (id === "true" || id === "false") {
          tokens.push({ type: "BOOLEAN", lexeme: id, literal: id === "true", line, col: startCol });
        } else if (KEYWORDS.has(id)) {
          tokens.push({ type: id.toUpperCase(), lexeme: id, line, col: startCol });
        } else {
          tokens.push({ type: "IDENTIFIER", lexeme: id, line, col: startCol });
        }
        continue;
      }
      throw new Error(`Lexer Error at ${line}:${col}: Unexpected character '${c}'`);
    }

    tokens.push({ type: "EOF", lexeme: "", line, col });
    return tokens;
  }

  class Parser {
    constructor(tokens) {
      this.tokens = tokens;
      this.cur = 0;
    }
    peek() { return this.tokens[this.cur]; }
    prev() { return this.tokens[this.cur - 1]; }
    isAtEnd() { return this.peek().type === "EOF"; }
    check(t) { return !this.isAtEnd() && this.peek().type === t; }
    advance() { if (!this.isAtEnd()) this.cur++; return this.prev(); }
    match(...types) {
      for (const t of types) {
        if (this.check(t)) {
          this.advance();
          return true;
        }
      }
      return false;
    }
    consume(t, msg) {
      if (this.check(t)) return this.advance();
      const p = this.peek();
      throw new Error(`Parse Error at ${p.line}:${p.col} (near '${p.lexeme}'): ${msg}`);
    }
    skipNL() { while (this.match("NEWLINE")) {} }
    consumeVar(msg) {
      if (this.check("IDENTIFIER") || this.check("A") || this.check("TEXT")) return this.advance();
      const p = this.peek();
      throw new Error(`Parse Error at ${p.line}:${p.col}: ${msg}`);
    }

    parseProgram() {
      this.skipNL();
      this.consume("START", "Program must begin with 'start'.");
      this.skipNL();
      const stmts = [];
      while (!this.check("END") && !this.isAtEnd()) {
        stmts.push(this.statement());
        this.skipNL();
      }
      this.consume("END", "Program must finish with 'end'.");
      this.skipNL();
      if (!this.isAtEnd()) throw new Error("Parse Error: Unexpected code after 'end'.");
      return stmts;
    }

    parseIf() {
      const cond = this.expr();
      this.skipNL();
      this.consume("{", "Expected '{' after if condition.");
      const thenB = this.block();
      this.skipNL();
      let elseB = null;
      if (this.match("ELSE")) {
        if (this.match("IF")) {
          elseB = [this.parseIf()];
        } else {
          this.skipNL();
          this.consume("{", "Expected '{' after 'else'.");
          elseB = this.block();
        }
      }
      return { type: "If", cond, thenB, elseB };
    }

    statement() {
      if (this.match("SET")) {
        if (this.match("ITEM")) {
          const index = this.expr();
          this.consume("OF", "Expected 'of' after item index.");
          const list = this.primary();
          this.consume("TO", "Expected 'to' before new value.");
          return { type: "SetItem", index, list, value: this.expr() };
        }
        const name = this.consumeVar("Expected variable name after 'set'.").lexeme;
        this.consume("TO", "Expected 'to' after variable name.");
        return { type: "Set", name, value: this.expr() };
      }
      if (this.match("PRINT")) return { type: "Print", value: this.expr() };
      if (this.match("CONVERT")) {
        const name = this.consumeVar("Expected variable name after 'convert'.").lexeme;
        this.consume("TO", "Expected 'to' after variable name.");
        const targetType = this.advance().lexeme;
        return { type: "Convert", name, targetType };
      }
      if (this.match("FIX")) {
        this.match("A");
        this.consume("WORD", "Expected 'word' after 'fix'.");
        const text = this.expr();
        this.consume("AT", "Expected 'at' after word.");
        const hasP = this.match("(");
        const x = this.expr();
        this.consume(",", "Expected ',' between x and y.");
        const y = this.expr();
        if (hasP) this.consume(")", "Expected ')'.");
        return { type: "FixWord", text, x, y };
      }
      if (this.match("ASK")) {
        let askType = "text";
        if (this.match("INTEGER", "DECIMAL", "TEXT")) {
          askType = this.prev().lexeme;
        }
        const prompt = this.expr();
        this.consume("INTO", "Expected 'into' after ask prompt.");
        const name = this.consumeVar("Expected variable name.").lexeme;
        return { type: "Ask", askType, prompt, name };
      }
      if (this.match("IF")) return this.parseIf();
      if (this.match("REPEAT")) {
        const count = this.expr();
        this.consume("TIMES", "Expected 'times'.");
        this.skipNL();
        this.consume("{", "Expected '{'.");
        return { type: "Repeat", count, body: this.block() };
      }
      if (this.match("WHILE")) {
        const cond = this.expr();
        this.skipNL();
        this.consume("{", "Expected '{'.");
        return { type: "While", cond, body: this.block() };
      }
      if (this.match("BREAK")) return { type: "Break" };
      if (this.match("CONTINUE")) return { type: "Continue" };
      if (this.match("FOR")) {
        this.consume("EACH", "Expected 'each' after 'for'.");
        const varName = this.consumeVar("Expected loop variable.").lexeme;
        this.consume("IN", "Expected 'in'.");
        const iterable = this.expr();
        this.skipNL();
        this.consume("{", "Expected '{'.");
        return { type: "ForEach", varName, iterable, body: this.block() };
      }
      if (this.match("DEFINE")) {
        const name = this.consumeVar("Expected function name.").lexeme;
        this.consume("(", "Expected '('.");
        const params = [];
        if (!this.check(")")) {
          do {
            params.push(this.consumeVar("Expected parameter.").lexeme);
          } while (this.match(","));
        }
        this.consume(")", "Expected ')'.");
        this.skipNL();
        this.consume("{", "Expected '{'.");
        return { type: "Define", name, params, body: this.block() };
      }
      if (this.match("RETURN")) {
        const value = (!this.check("NEWLINE") && !this.check("}")) ? this.expr() : null;
        return { type: "Return", value };
      }
      if (this.match("APPEND")) {
        const value = this.expr();
        this.consume("TO", "Expected 'to'.");
        return { type: "Append", value, list: this.primary() };
      }
      if (this.match("PREPEND")) {
        const value = this.expr();
        this.consume("TO", "Expected 'to'.");
        return { type: "Prepend", value, list: this.primary() };
      }
      if (this.match("PUT")) {
        const key = this.expr();
        this.consume("AS", "Expected 'as'.");
        const value = this.expr();
        this.consume("IN", "Expected 'in'.");
        return { type: "Put", key, value, map: this.primary() };
      }
      if (this.match("SORT")) return { type: "Sort", list: this.primary() };
      if (this.match("REVERSE")) return { type: "Reverse", list: this.primary() };
      if (this.check("IDENTIFIER") || this.check("A")) {
        return { type: "ExprStmt", expr: this.expr() };
      }
      const p = this.peek();
      throw new Error(`Parse Error at ${p.line}:${p.col} (near '${p.lexeme}'): Expected statement.`);
    }

    block() {
      this.skipNL();
      const stmts = [];
      while (!this.check("}") && !this.isAtEnd()) {
        stmts.push(this.statement());
        this.skipNL();
      }
      this.consume("}", "Expected '}'.");
      return stmts;
    }

    expr() { return this.logicalOr(); }

    logicalOr() {
      let left = this.logicalAnd();
      while (this.match("OR")) {
        left = { type: "Logical", op: "OR", left, right: this.logicalAnd() };
      }
      return left;
    }

    logicalAnd() {
      let left = this.comparison();
      while (this.match("AND")) {
        left = { type: "Logical", op: "AND", left, right: this.comparison() };
      }
      return left;
    }

    comparison() {
      if (this.match("NOT")) return { type: "Not", operand: this.comparison() };
      const left = this.arith();
      if (this.match("IS")) {
        let op;
        if (this.match("GREATER")) {
          this.consume("THAN", "Expected 'than'.");
          if (this.match("OR")) {
            this.consume("EQUAL", "Expected 'equal'.");
            this.consume("TO", "Expected 'to'.");
            op = ">=";
          } else {
            op = ">";
          }
        } else if (this.match("LESS")) {
          this.consume("THAN", "Expected 'than'.");
          if (this.match("OR")) {
            this.consume("EQUAL", "Expected 'equal'.");
            this.consume("TO", "Expected 'to'.");
            op = "<=";
          } else {
            op = "<";
          }
        } else if (this.match("NOT")) {
          this.consume("EQUAL", "Expected 'equal'.");
          this.consume("TO", "Expected 'to'.");
          op = "!=";
        } else if (this.match("EQUAL")) {
          this.consume("TO", "Expected 'to'.");
          op = "==";
        } else {
          throw new Error("Parse Error: Expected comparison operator after 'is'.");
        }
        return { type: "Cmp", op, left, right: this.arith() };
      }
      return left;
    }

    arith() {
      if (this.match("ADD")) {
        const left = this.arith();
        this.consume("AND", "Expected 'and'.");
        return { type: "Bin", op: "+", left, right: this.arith() };
      }
      if (this.match("SUBTRACT")) {
        const amount = this.arith();
        this.consume("FROM", "Expected 'from'.");
        return { type: "Bin", op: "-", left: this.arith(), right: amount };
      }
      if (this.match("MULTIPLY")) {
        const left = this.arith();
        this.consume("BY", "Expected 'by'.");
        return { type: "Bin", op: "*", left, right: this.arith() };
      }
      if (this.match("DIVIDE")) {
        const left = this.arith();
        this.consume("BY", "Expected 'by'.");
        return { type: "Bin", op: "/", left, right: this.arith() };
      }
      if (this.match("REMAINDER")) {
        this.consume("OF", "Expected 'of'.");
        const left = this.arith();
        this.consume("DIVIDED", "Expected 'divided'.");
        this.consume("BY", "Expected 'by'.");
        return { type: "Bin", op: "%", left, right: this.arith() };
      }
      if (this.match("POWER")) {
        const left = this.arith();
        this.consume("TO", "Expected 'to'.");
        return { type: "Bin", op: "**", left, right: this.arith() };
      }
      if (this.match("SQUARE")) {
        this.consume("ROOT", "Expected 'root'.");
        this.consume("OF", "Expected 'of'.");
        return { type: "MathUnary", op: "SQRT", operand: this.arith() };
      }
      if (this.match("ABSOLUTE")) {
        this.consume("OF", "Expected 'of'.");
        return { type: "MathUnary", op: "ABS", operand: this.arith() };
      }
      if (this.match("ROUND")) {
        return { type: "MathUnary", op: "ROUND", operand: this.arith() };
      }
      if (this.match("FLOOR")) {
        this.consume("OF", "Expected 'of'.");
        return { type: "MathUnary", op: "FLOOR", operand: this.arith() };
      }
      if (this.match("CEILING")) {
        this.consume("OF", "Expected 'of'.");
        return { type: "MathUnary", op: "CEIL", operand: this.arith() };
      }
      if (this.match("MINIMUM")) {
        this.consume("OF", "Expected 'of'.");
        const left = this.arith();
        this.consume("AND", "Expected 'and'.");
        return { type: "Bin", op: "MIN", left, right: this.arith() };
      }
      if (this.match("MAXIMUM")) {
        this.consume("OF", "Expected 'of'.");
        const left = this.arith();
        this.consume("AND", "Expected 'and'.");
        return { type: "Bin", op: "MAX", left, right: this.arith() };
      }
      return this.primary();
    }

    primary() {
      if (this.match("NUMBER", "STRING", "BOOLEAN")) {
        return { type: "Lit", value: this.prev().literal };
      }
      if (this.match("IDENTIFIER", "A", "TEXT")) {
        const name = this.prev().lexeme;
        if (this.match("(")) {
          const args = [];
          if (!this.check(")")) {
            do { args.push(this.expr()); } while (this.match(","));
          }
          this.consume(")", "Expected ')'.");
          return { type: "Call", name, args };
        }
        return { type: "Var", name };
      }
      if (this.match("GET")) {
        if (this.match("ITEM")) {
          const index = this.expr();
          this.consume("FROM", "Expected 'from'.");
          return { type: "GetItem", index, target: this.primary() };
        }
        const key = this.expr();
        this.consume("FROM", "Expected 'from'.");
        return { type: "MapGet", key, map: this.primary() };
      }
      if (this.match("HAS")) {
        const key = this.expr();
        this.consume("IN", "Expected 'in'.");
        return { type: "MapHas", key, map: this.primary() };
      }
      if (this.match("POP")) {
        this.consume("FROM", "Expected 'from'.");
        return { type: "Pop", list: this.primary() };
      }
      if (this.match("DEQUEUE")) {
        this.consume("FROM", "Expected 'from'.");
        return { type: "Dequeue", list: this.primary() };
      }
      if (this.match("LENGTH")) {
        this.consume("OF", "Expected 'of'.");
        return { type: "LengthOf", target: this.primary() };
      }
      if (this.match("UPPERCASE")) return { type: "UnaryStr", op: "UPPER", target: this.primary() };
      if (this.match("LOWERCASE")) return { type: "UnaryStr", op: "LOWER", target: this.primary() };
      if (this.match("TRIM")) return { type: "UnaryStr", op: "TRIM", target: this.primary() };
      if (this.match("SPLIT")) {
        const target = this.primary();
        this.consume("BY", "Expected 'by'.");
        return { type: "Split", target, delim: this.primary() };
      }
      if (this.match("JOIN")) {
        const list = this.primary();
        this.consume("WITH", "Expected 'with'.");
        return { type: "Join", list, delim: this.primary() };
      }
      if (this.match("CONTAINS")) {
        const needle = this.primary();
        this.consume("IN", "Expected 'in'.");
        return { type: "Contains", needle, haystack: this.primary() };
      }
      if (this.match("SUBSTRING")) {
        this.consume("OF", "Expected 'of'.");
        const target = this.primary();
        this.consume("FROM", "Expected 'from'.");
        const start = this.arith();
        this.consume("TO", "Expected 'to'.");
        const end = this.arith();
        return { type: "Substring", target, start, end };
      }
      if (this.match("REPLACE")) {
        const needle = this.primary();
        this.consume("WITH", "Expected 'with'.");
        const replacement = this.primary();
        this.consume("IN", "Expected 'in'.");
        const target = this.primary();
        return { type: "Replace", needle, replacement, target };
      }
      if (this.match("FIND")) {
        const needle = this.primary();
        this.consume("IN", "Expected 'in'.");
        const target = this.primary();
        return { type: "Find", needle, target };
      }
      if (this.match("{")) {
        this.consume("}", "Expected '}' for empty map.");
        return { type: "MapLit" };
      }
      if (this.match("[")) {
        const elements = [];
        if (!this.check("]")) {
          do { elements.push(this.expr()); } while (this.match(","));
        }
        this.consume("]", "Expected ']'.");
        return { type: "List", elements };
      }
      if (this.match("(")) {
        const e = this.expr();
        this.consume(")", "Expected ')'.");
        return e;
      }
      const p = this.peek();
      throw new Error(`Parse Error at ${p.line}:${p.col}: Expected expression.`);
    }
  }

  class ReturnSignal { constructor(value) { this.value = value; } }
  class BreakSignal {}
  class ContinueSignal {}

  function executeProgram(stmts, onPrint, onFixWord, customInputLines = []) {
    const globals = {};
    const localScopes = [];
    const funcs = {};
    let inputIdx = 0;
    let steps = 0;
    const MAX_STEPS = 50000;

    function tick() {
      if (++steps > MAX_STEPS) {
        throw new Error("Runtime Error: Execution limit exceeded (possible infinite loop).");
      }
    }

    function loadVar(name) {
      if (localScopes.length > 0 && name in localScopes[localScopes.length - 1]) {
        return localScopes[localScopes.length - 1][name];
      }
      if (name in globals) return globals[name];
      throw new Error(`Runtime Error: Undefined variable '${name}'.`);
    }

    function storeVar(name, val) {
      if (localScopes.length > 0) localScopes[localScopes.length - 1][name] = val;
      else globals[name] = val;
    }

    function evalExpr(e) {
      tick();
      switch (e.type) {
        case "Lit": return e.value;
        case "Var": return loadVar(e.name);
        case "List": return e.elements.map(evalExpr);
        case "MapLit": return new Map();
        case "Bin": {
          const l = evalExpr(e.left);
          const r = evalExpr(e.right);
          if (e.op === "+") return l + r;
          if (e.op === "-") return l - r;
          if (e.op === "*") return l * r;
          if (e.op === "/") {
            if (r === 0) throw new Error("Runtime Error: Division by zero.");
            return l / r;
          }
          if (e.op === "%") {
            if (r === 0) throw new Error("Runtime Error: Division by zero.");
            return l % r;
          }
          if (e.op === "**") return Math.pow(l, r);
          if (e.op === "MIN") return Math.min(l, r);
          if (e.op === "MAX") return Math.max(l, r);
          break;
        }
        case "MathUnary": {
          const v = Number(evalExpr(e.operand));
          if (e.op === "SQRT") return Math.sqrt(v);
          if (e.op === "ABS") return Math.abs(v);
          if (e.op === "ROUND") return Math.round(v);
          if (e.op === "FLOOR") return Math.floor(v);
          if (e.op === "CEIL") return Math.ceil(v);
          break;
        }
        case "Cmp": {
          const l = evalExpr(e.left);
          const r = evalExpr(e.right);
          if (e.op === ">") return l > r;
          if (e.op === "<") return l < r;
          if (e.op === ">=") return l >= r;
          if (e.op === "<=") return l <= r;
          if (e.op === "!=") return l !== r;
          return l === r;
        }
        case "Logical": {
          const l = evalExpr(e.left);
          if (e.op === "AND") return Boolean(l && evalExpr(e.right));
          return Boolean(l || evalExpr(e.right));
        }
        case "Not": return !evalExpr(e.operand);
        case "GetItem": {
          const idx = evalExpr(e.index);
          const target = evalExpr(e.target);
          return target[idx];
        }
        case "MapGet": {
          const k = evalExpr(e.key);
          const m = evalExpr(e.map);
          if (!m.has(k)) throw new Error(`Runtime Error: Key not found: ${k}`);
          return m.get(k);
        }
        case "MapHas": return evalExpr(e.map).has(evalExpr(e.key));
        case "Pop": {
          const l = evalExpr(e.list);
          if (l.length === 0) throw new Error("Runtime Error: Cannot pop from empty list.");
          return l.pop();
        }
        case "Dequeue": {
          const l = evalExpr(e.list);
          if (l.length === 0) throw new Error("Runtime Error: Cannot dequeue from empty list.");
          return l.shift();
        }
        case "LengthOf": return evalExpr(e.target).length;
        case "UnaryStr": {
          const s = String(evalExpr(e.target));
          if (e.op === "UPPER") return s.toUpperCase();
          if (e.op === "LOWER") return s.toLowerCase();
          return s.trim();
        }
        case "Split": return String(evalExpr(e.target)).split(String(evalExpr(e.delim)));
        case "Join": return evalExpr(e.list).join(String(evalExpr(e.delim)));
        case "Contains": {
          const needle = evalExpr(e.needle);
          const hay = evalExpr(e.haystack);
          if (Array.isArray(hay) || typeof hay === "string") return hay.includes(needle);
          if (hay instanceof Map) return hay.has(needle);
          return false;
        }
        case "Substring": {
          const s = String(evalExpr(e.target));
          return s.substring(Number(evalExpr(e.start)), Number(evalExpr(e.end)));
        }
        case "Replace": {
          const needle = String(evalExpr(e.needle));
          const repl = String(evalExpr(e.replacement));
          const target = String(evalExpr(e.target));
          return target.split(needle).join(repl);
        }
        case "Find": {
          const needle = String(evalExpr(e.needle));
          const target = String(evalExpr(e.target));
          return target.indexOf(needle);
        }
        case "Call": {
          const fn = funcs[e.name];
          if (!fn) throw new Error(`Runtime Error: Undefined function '${e.name}'.`);
          const args = e.args.map(evalExpr);
          const frame = {};
          fn.params.forEach((p, idx) => { frame[p] = args[idx]; });
          localScopes.push(frame);
          try {
            runBlock(fn.body);
            localScopes.pop();
            return 0;
          } catch (sig) {
            localScopes.pop();
            if (sig instanceof ReturnSignal) return sig.value;
            throw sig;
          }
        }
      }
    }

    function formatVal(v) {
      if (Array.isArray(v)) return "[" + v.map(formatVal).join(", ") + "]";
      return String(v);
    }

    function runBlock(list) {
      for (const s of list) {
        tick();
        switch (s.type) {
          case "Set": storeVar(s.name, evalExpr(s.value)); break;
          case "SetItem": {
            const idx = evalExpr(s.index);
            const arr = evalExpr(s.list);
            const val = evalExpr(s.value);
            arr[idx] = val;
            break;
          }
          case "Convert": {
            const cur = loadVar(s.name);
            if (s.targetType === "integer") storeVar(s.name, parseInt(cur, 10));
            else if (s.targetType === "decimal") storeVar(s.name, parseFloat(cur));
            else if (s.targetType === "string") storeVar(s.name, String(cur));
            else if (s.targetType === "boolean") storeVar(s.name, Boolean(cur));
            break;
          }
          case "Print": onPrint(formatVal(evalExpr(s.value))); break;
          case "FixWord": onFixWord(String(evalExpr(s.text)), Number(evalExpr(s.x)), Number(evalExpr(s.y))); break;
          case "Ask": {
            let val;
            if (inputIdx < customInputLines.length) {
              val = customInputLines[inputIdx++];
            } else {
              val = window.prompt(String(evalExpr(s.prompt))) || "";
            }
            const trimmed = String(val).trim();
            if (s.askType === "integer") {
              val = parseInt(trimmed, 10) || 0;
            } else if (s.askType === "decimal") {
              val = parseFloat(trimmed) || 0;
            } else if (s.askType !== "text" && trimmed !== "" && !isNaN(Number(trimmed))) {
              val = Number(trimmed);
            }
            storeVar(s.name, val);
            break;
          }
          case "If":
            if (evalExpr(s.cond)) runBlock(s.thenB);
            else if (s.elseB) runBlock(s.elseB);
            break;
          case "Repeat": {
            const n = evalExpr(s.count);
            for (let i = 0; i < n; i++) {
              tick();
              try { runBlock(s.body); }
              catch (sig) {
                if (sig instanceof BreakSignal) break;
                if (sig instanceof ContinueSignal) continue;
                throw sig;
              }
            }
            break;
          }
          case "While": {
            while (evalExpr(s.cond)) {
              tick();
              try { runBlock(s.body); }
              catch (sig) {
                if (sig instanceof BreakSignal) break;
                if (sig instanceof ContinueSignal) continue;
                throw sig;
              }
            }
            break;
          }
          case "Break": throw new BreakSignal();
          case "Continue": throw new ContinueSignal();
          case "ForEach": {
            const arr = evalExpr(s.iterable);
            for (const item of arr) {
              tick();
              storeVar(s.varName, item);
              try { runBlock(s.body); }
              catch (sig) {
                if (sig instanceof BreakSignal) break;
                if (sig instanceof ContinueSignal) continue;
                throw sig;
              }
            }
            break;
          }
          case "Append": evalExpr(s.list).push(evalExpr(s.value)); break;
          case "Prepend": evalExpr(s.list).unshift(evalExpr(s.value)); break;
          case "Put": evalExpr(s.map).set(evalExpr(s.key), evalExpr(s.value)); break;
          case "Sort":
            evalExpr(s.list).sort((a, b) =>
              typeof a === "number" && typeof b === "number" ? a - b : String(a).localeCompare(String(b))
            );
            break;
          case "Reverse": evalExpr(s.list).reverse(); break;
          case "Define": funcs[s.name] = s; break;
          case "Return": throw new ReturnSignal(s.value ? evalExpr(s.value) : 0);
          case "ExprStmt": evalExpr(s.expr); break;
        }
      }
    }

    runBlock(stmts);
  }

  global.TuntunRunner = {
    run(source, customInputLines = []) {
      const output = [];
      const canvasDraws = [];
      try {
        const tokens = tokenize(source);
        const ast = new Parser(tokens).parseProgram();
        executeProgram(
          ast,
          (msg) => output.push(msg),
          (text, x, y) => canvasDraws.push({ text, x, y }),
          customInputLines
        );
        return { ok: true, output, canvasDraws, error: null };
      } catch (err) {
        return { ok: false, output, canvasDraws, error: err.message || String(err) };
      }
    }
  };
})(window);
