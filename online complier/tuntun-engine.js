const EXAMPLES = {
  hello: `start
  # Math & variables
  set x to add 5 and 6
  print x

  set y to subtract 3 from 10
  print y

  if x is greater than 10 {
    print "x is greater than 10"
  } else {
    print "x is 10 or less"
  }

  repeat 3 times {
    print "Hello from Tuntun!"
  }
end`,
  functions: `start
  define fib(n) {
    if n is less than 2 {
      return n
    }
    return add fib(subtract 1 from n) and fib(subtract 2 from n)
  }

  print fib(10)

  set scores to {}
  put "viraj" as 100 in scores
  print get "viraj" from scores
end`,
  canvas: `start
  fix a word "Hello Tuntun!" at 180, 180
  fix a word "Running in Browser" at 165, 220
  print "Rendered on Canvas!"
end`
};

const KEYWORDS = new Set([
  "start", "end", "set", "to", "print", "fix", "a", "word", "at",
  "ask", "into", "add", "and", "subtract", "from", "multiply", "by", "divide",
  "remainder", "of", "divided",
  "if", "else", "is", "greater", "less", "equal", "than", "or", "not",
  "repeat", "times", "while", "break", "continue", "for", "each", "in",
  "define", "return", "true", "false",
  "append", "prepend", "pop", "dequeue", "get", "item", "length",
  "put", "as", "has", "sort", "reverse",
  "uppercase", "lowercase", "split", "join", "with", "contains",
  "convert", "integer", "decimal", "text",
  "power", "square", "root", "absolute", "round", "floor", "ceiling", "minimum", "maximum",
  "trim", "substring", "replace", "find",
  "draw", "circle", "box", "size", "color", "wait", "seconds", "fetch",
  "try", "catch", "random", "between", "current", "date", "time"
]);

function tokenize(source) {
  const tokens = [];
  let i = 0, line = 1, col = 1;
  while (i < source.length) {
    const c = source[i];
    if (c === " " || c === "\r" || c === "\t") { i++; col++; continue; }
    if (c === "\n") { tokens.push({ type: "NEWLINE", lexeme: "\\n", line, col }); i++; line++; col = 1; continue; }
    if (c === "#" || (c === "/" && source[i + 1] === "/")) {
      while (i < source.length && source[i] !== "\n") i++;
      continue;
    }
    if ("{}()[],".includes(c)) {
      tokens.push({ type: c, lexeme: c, line, col });
      i++; col++; continue;
    }
    if (c === '"') {
      const startCol = col;
      i++; col++;
      let str = "";
      while (i < source.length && source[i] !== '"') {
        if (source[i] === "\n") throw new Error(`Lexer Error at ${line}:${startCol}: Unterminated string.`);
        str += source[i++]; col++;
      }
      if (i >= source.length) throw new Error(`Lexer Error at ${line}:${startCol}: Unterminated string.`);
      i++; col++;
      tokens.push({ type: "STRING", lexeme: str, literal: str, line, col: startCol });
      continue;
    }
    if (/[0-9]/.test(c) || (c === "-" && /[0-9]/.test(source[i + 1]))) {
      const startCol = col;
      let num = "";
      if (c === "-") { num += source[i++]; col++; }
      while (i < source.length && /[0-9.]/.test(source[i])) { num += source[i++]; col++; }
      tokens.push({ type: "NUMBER", lexeme: num, literal: Number(num), line, col: startCol });
      continue;
    }
    if (/[a-zA-Z_]/.test(c)) {
      const startCol = col;
      let id = "";
      while (i < source.length && /[a-zA-Z0-9_]/.test(source[i])) { id += source[i++]; col++; }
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
  constructor(tokens) { this.tokens = tokens; this.cur = 0; }
  peek() { return this.tokens[this.cur]; }
  prev() { return this.tokens[this.cur - 1]; }
  isAtEnd() { return this.peek().type === "EOF"; }
  check(t) { return !this.isAtEnd() && this.peek().type === t; }
  advance() { if (!this.isAtEnd()) this.cur++; return this.prev(); }
  match(...types) {
    for (const t of types) if (this.check(t)) { this.advance(); return true; }
    return false;
  }
  consume(t, msg) {
    if (this.check(t)) return this.advance();
    const p = this.peek();
    throw new Error(`Parse Error at ${p.line}:${p.col} (near '${p.lexeme}'): ${msg}`);
  }
  skipNL() { while (this.match("NEWLINE")) {} }
  consumeVar(msg) {
    if (this.check("IDENTIFIER") || this.check("A") || this.check("ITEM") || this.check("SQUARE")) return this.advance();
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

  statement() {
    if (this.match("SET")) {
      if (this.match("COLOR")) {
        this.consume("TO", "Expected 'to' after 'set color'.");
        return { type: "SetColor", color: this.expr() };
      }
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
      let targetType = "auto";
      if (this.match("INTEGER")) targetType = "integer";
      else if (this.match("DECIMAL")) targetType = "decimal";
      else if (this.match("TEXT")) targetType = "string";
      const prompt = this.expr();
      this.consume("INTO", "Expected 'into' after ask prompt.");
      const name = this.consumeVar("Expected variable name.").lexeme;
      return { type: "Ask", prompt, name, targetType };
    }
    if (this.match("CONVERT")) {
      const name = this.consumeVar("Expected variable name.").lexeme;
      this.consume("TO", "Expected 'to'.");
      let targetType = "string";
      if (this.match("INTEGER")) targetType = "integer";
      else if (this.match("DECIMAL")) targetType = "decimal";
      else if (this.match("TEXT")) targetType = "string";
      else if (this.check("IDENTIFIER") && (this.peek().lexeme === "string" || this.peek().lexeme === "boolean")) {
        targetType = this.advance().lexeme;
      } else throw new Error("Parse Error: Expected target type.");
      return { type: "Convert", name, targetType };
    }
    if (this.match("IF")) {
      const cond = this.expr();
      this.skipNL();
      this.consume("{", "Expected '{' after if condition.");
      const thenB = this.block();
      this.skipNL();
      let elseB = null;
      if (this.match("ELSE")) {
        this.skipNL();
        if (this.match("IF")) {
          const elifCond = this.expr();
          this.skipNL();
          this.consume("{", "Expected '{' after else if.");
          const elifThen = this.block();
          this.skipNL();
          let elifElse = null;
          if (this.match("ELSE")) { this.skipNL(); this.consume("{", "Expected '{'."); elifElse = this.block(); }
          elseB = [{ type: "If", cond: elifCond, thenB: elifThen, elseB: elifElse }];
        } else {
          this.consume("{", "Expected '{' after 'else'.");
          elseB = this.block();
        }
      }
      return { type: "If", cond, thenB, elseB };
    }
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
        do { params.push(this.consumeVar("Expected parameter.").lexeme); } while (this.match(","));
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
    if (this.match("DRAW")) {
      if (this.match("CIRCLE")) {
        this.consume("AT", "Expected 'at'.");
        const x = this.expr(); this.consume(",", "Expected ','.");
        const y = this.expr(); this.consume("SIZE", "Expected 'size'.");
        return { type: "DrawCircle", x, y, size: this.expr() };
      }
      if (this.match("BOX")) {
        this.consume("AT", "Expected 'at'.");
        const x = this.expr(); this.consume(",", "Expected ','.");
        const y = this.expr(); this.consume("SIZE", "Expected 'size'.");
        const w = this.expr(); this.consume(",", "Expected ','.");
        return { type: "DrawBox", x, y, w, h: this.expr() };
      }
      throw new Error("Parse Error: Expected 'circle' or 'box' after 'draw'.");
    }
    if (this.match("TRY")) {
      this.skipNL(); this.consume("{", "Expected '{'.");
      const tryB = this.block();
      this.skipNL(); this.consume("CATCH", "Expected 'catch'.");
      const errVar = this.consumeVar("Expected error variable.").lexeme;
      this.skipNL(); this.consume("{", "Expected '{'.");
      return { type: "TryCatch", tryB, errVar, catchB: this.block() };
    }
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
      if (this.match("NOT")) { this.consume("EQUAL", "Expected 'equal'."); this.consume("TO", "Expected 'to'."); op = "!="; }
      else if (this.match("GREATER")) {
        this.consume("THAN", "Expected 'than'.");
        if (this.match("OR")) { this.consume("EQUAL", "Expected 'equal'."); this.consume("TO", "Expected 'to'."); op = ">="; }
        else op = ">";
      } else if (this.match("LESS")) {
        this.consume("THAN", "Expected 'than'.");
        if (this.match("OR")) { this.consume("EQUAL", "Expected 'equal'."); this.consume("TO", "Expected 'to'."); op = "<="; }
        else op = "<";
      } else if (this.match("EQUAL")) { this.consume("TO", "Expected 'to'."); op = "=="; }
      else throw new Error("Parse Error: Expected comparison after 'is'.");
      return { type: "Cmp", op, left, right: this.arith() };
    }
    return left;
  }

  arith() {
    if (this.match("ADD")) {
      const left = this.arith(); this.consume("AND", "Expected 'and'.");
      return { type: "Bin", op: "+", left, right: this.arith() };
    }
    if (this.match("SUBTRACT")) {
      const amount = this.arith(); this.consume("FROM", "Expected 'from'.");
      return { type: "Bin", op: "-", left: this.arith(), right: amount };
    }
    if (this.match("MULTIPLY")) {
      const left = this.arith(); this.consume("BY", "Expected 'by'.");
      return { type: "Bin", op: "*", left, right: this.arith() };
    }
    if (this.match("DIVIDE")) {
      const left = this.arith(); this.consume("BY", "Expected 'by'.");
      return { type: "Bin", op: "/", left, right: this.arith() };
    }
    if (this.match("REMAINDER")) {
      this.consume("OF", "Expected 'of'.");
      const left = this.arith();
      this.consume("DIVIDED", "Expected 'divided'.");
      this.consume("BY", "Expected 'by'.");
      return { type: "Bin", op: "%", left, right: this.arith() };
    }
    return this.primary();
  }

  primary() {
    if (this.match("NUMBER", "STRING", "BOOLEAN")) return { type: "Lit", value: this.prev().literal };
    if (this.match("IDENTIFIER", "A")) {
      const name = this.prev().lexeme;
      if (this.match("(")) {
        const args = [];
        if (!this.check(")")) { do { args.push(this.expr()); } while (this.match(",")); }
        this.consume(")", "Expected ')'.");
        return { type: "Call", name, args };
      }
      return { type: "Var", name };
    }
    if (this.match("GET")) {
      if (this.match("ITEM")) {
        const index = this.expr(); this.consume("FROM", "Expected 'from'.");
        return { type: "GetItem", index, target: this.primary() };
      }
      const key = this.expr(); this.consume("FROM", "Expected 'from'.");
      return { type: "MapGet", key, map: this.primary() };
    }
    if (this.match("HAS")) {
      const key = this.expr(); this.consume("IN", "Expected 'in'.");
      return { type: "MapHas", key, map: this.primary() };
    }
    if (this.match("POP")) { this.consume("FROM", "Expected 'from'."); return { type: "Pop", list: this.primary() }; }
    if (this.match("DEQUEUE")) { this.consume("FROM", "Expected 'from'."); return { type: "Dequeue", list: this.primary() }; }
    if (this.match("LENGTH")) { this.consume("OF", "Expected 'of'."); return { type: "LengthOf", target: this.primary() }; }
    if (this.match("UPPERCASE")) return { type: "UnaryStr", op: "UPPER", target: this.primary() };
    if (this.match("LOWERCASE")) return { type: "UnaryStr", op: "LOWER", target: this.primary() };
    if (this.match("SPLIT")) {
      const target = this.primary(); this.consume("BY", "Expected 'by'.");
      return { type: "Split", target, delim: this.primary() };
    }
    if (this.match("JOIN")) {
      const list = this.primary(); this.consume("WITH", "Expected 'with'.");
      return { type: "Join", list, delim: this.primary() };
    }
    if (this.match("CONTAINS")) {
      const needle = this.primary(); this.consume("IN", "Expected 'in'.");
      return { type: "Contains", needle, haystack: this.primary() };
    }
    if (this.match("RANDOM")) {
      this.consume("BETWEEN", "Expected 'between'.");
      const min = this.arith(); this.consume("AND", "Expected 'and'.");
      return { type: "RandomBetween", min, max: this.arith() };
    }
    if (this.match("CURRENT")) {
      if (this.match("DATE")) return { type: "CurrentDate" };
      if (this.match("TIME")) return { type: "CurrentTime" };
      throw new Error("Parse Error: Expected 'date' or 'time'.");
    }
    if (this.match("{")) { this.consume("}", "Expected '}' for empty map."); return { type: "MapLit" }; }
    if (this.match("[")) {
      const elements = [];
      if (!this.check("]")) { do { elements.push(this.expr()); } while (this.match(",")); }
      this.consume("]", "Expected ']'.");
      return { type: "List", elements };
    }
    if (this.match("(")) {
      const e = this.expr(); this.consume(")", "Expected ')'."); return e;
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
    switch (e.type) {
      case "Lit": return e.value;
      case "Var": return loadVar(e.name);
      case "List": return e.elements.map(evalExpr);
      case "MapLit": return new Map();
      case "Bin": {
        const l = evalExpr(e.left), r = evalExpr(e.right);
        if (e.op === "+") return l + r;
        if (e.op === "-") return l - r;
        if (e.op === "*") return l * r;
        if (e.op === "/") { if (r === 0) throw new Error("Runtime Error: Division by zero."); return l / r; }
        if (e.op === "%") { if (r === 0) throw new Error("Runtime Error: Division by zero."); return l % r; }
      }
      case "Cmp": {
        const l = evalExpr(e.left), r = evalExpr(e.right);
        if (e.op === ">") return l > r;
        if (e.op === "<") return l < r;
        return l === r;
      }
      case "Logical": {
        const l = evalExpr(e.left), r = evalExpr(e.right);
        return e.op === "AND" ? (l && r) : (l || r);
      }
      case "Not": return !evalExpr(e.operand);
      case "GetItem": {
        const idx = evalExpr(e.index), target = evalExpr(e.target);
        return target[idx];
      }
      case "MapGet": {
        const k = evalExpr(e.key), m = evalExpr(e.map);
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
        return e.op === "UPPER" ? s.toUpperCase() : s.toLowerCase();
      }
      case "Split": return String(evalExpr(e.target)).split(String(evalExpr(e.delim)));
      case "Join": return evalExpr(e.list).join(String(evalExpr(e.delim)));
      case "Contains": {
        const needle = evalExpr(e.needle), hay = evalExpr(e.haystack);
        if (Array.isArray(hay) || typeof hay === "string") return hay.includes(needle);
        if (hay instanceof Map) return hay.has(needle);
        return false;
      }
      case "RandomBetween": {
        const min = Math.ceil(evalExpr(e.min)), max = Math.floor(evalExpr(e.max));
        return Math.floor(Math.random() * (max - min + 1)) + min;
      }
      case "CurrentDate": return new Date().toISOString().slice(0, 10);
      case "CurrentTime": return new Date().toTimeString().slice(0, 8);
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
      switch (s.type) {
        case "Set": storeVar(s.name, evalExpr(s.value)); break;
        case "SetItem": {
          const idx = evalExpr(s.index), arr = evalExpr(s.list), val = evalExpr(s.value);
          arr[idx] = val;
          break;
        }
        case "Print": onPrint(formatVal(evalExpr(s.value))); break;
        case "FixWord": onFixWord(String(evalExpr(s.text)), Number(evalExpr(s.x)), Number(evalExpr(s.y))); break;
        case "SetColor": ctx.fillStyle = String(evalExpr(s.color)); break;
        case "DrawCircle": {
          ctx.beginPath();
          ctx.arc(Number(evalExpr(s.x)), Number(evalExpr(s.y)), Number(evalExpr(s.size)) / 2, 0, Math.PI * 2);
          ctx.fill();
          break;
        }
        case "DrawBox": {
          ctx.fillRect(Number(evalExpr(s.x)), Number(evalExpr(s.y)), Number(evalExpr(s.w)), Number(evalExpr(s.h)));
          break;
        }
        case "TryCatch": {
          try { runBlock(s.tryB); }
          catch (err) {
            if (err instanceof ReturnSignal || err instanceof BreakSignal || err instanceof ContinueSignal) throw err;
            storeVar(s.errVar, err.message);
            runBlock(s.catchB);
          }
          break;
        }
        case "Ask": {
          let val;
          if (inputIdx < customInputLines.length) {
            val = customInputLines[inputIdx++];
          } else {
            val = window.prompt(String(evalExpr(s.prompt))) || "";
          }
          const trimmed = val.trim();
          if (trimmed !== "" && !isNaN(Number(trimmed))) {
            val = Number(trimmed);
          }
          storeVar(s.name, val);
          break;
        }
        case "If": if (evalExpr(s.cond)) runBlock(s.thenB); else if (s.elseB) runBlock(s.elseB); break;
        case "Repeat": {
          const n = evalExpr(s.count);
          for (let i = 0; i < n; i++) {
            try { runBlock(s.body); }
            catch (sig) { if (sig instanceof BreakSignal) break; if (sig instanceof ContinueSignal) continue; throw sig; }
          }
          break;
        }
        case "While": {
          while (evalExpr(s.cond)) {
            try { runBlock(s.body); }
            catch (sig) { if (sig instanceof BreakSignal) break; if (sig instanceof ContinueSignal) continue; throw sig; }
          }
          break;
        }
        case "Break": throw new BreakSignal();
        case "Continue": throw new ContinueSignal();
        case "ForEach": {
          const arr = evalExpr(s.iterable);
          for (const item of arr) {
            storeVar(s.varName, item);
            try { runBlock(s.body); }
            catch (sig) { if (sig instanceof BreakSignal) break; if (sig instanceof ContinueSignal) continue; throw sig; }
          }
          break;
        }
        case "Append": evalExpr(s.list).push(evalExpr(s.value)); break;
        case "Prepend": evalExpr(s.list).unshift(evalExpr(s.value)); break;
        case "Put": evalExpr(s.map).set(evalExpr(s.key), evalExpr(s.value)); break;
        case "Sort": evalExpr(s.list).sort((a, b) => (typeof a === "number" && typeof b === "number") ? a - b : String(a).localeCompare(String(b))); break;
        case "Reverse": evalExpr(s.list).reverse(); break;
        case "Define": funcs[s.name] = s; break;
        case "Return": throw new ReturnSignal(s.value ? evalExpr(s.value) : 0);
        case "ExprStmt": evalExpr(s.expr); break;
      }
    }
  }

  runBlock(stmts);
}

// UI Wiring
const editor = document.getElementById("codeEditor");
const lineNumbers = document.getElementById("lineNumbers");
const consoleOutput = document.getElementById("consoleOutput");
const statusBadge = document.getElementById("statusBadge");
const canvas = document.getElementById("tuntunCanvas");
const ctx = canvas.getContext("2d");

function updateLineNumbers() {
  const count = editor.value.split("\n").length;
  lineNumbers.textContent = Array.from({ length: count }, (_, i) => i + 1).join("\n");
}

editor.addEventListener("input", updateLineNumbers);
editor.addEventListener("scroll", () => { lineNumbers.scrollTop = editor.scrollTop; });
editor.addEventListener("keydown", (e) => {
  if (e.key === "Tab") {
    e.preventDefault();
    const start = editor.selectionStart, end = editor.selectionEnd;
    editor.value = editor.value.substring(0, start) + "  " + editor.value.substring(end);
    editor.selectionStart = editor.selectionEnd = start + 2;
    updateLineNumbers();
  }
});

document.getElementById("examples").addEventListener("change", (e) => {
  editor.value = EXAMPLES[e.target.value];
  updateLineNumbers();
});

document.querySelectorAll(".tab").forEach((tab) => {
  tab.addEventListener("click", () => {
    document.querySelectorAll(".tab").forEach((t) => t.classList.remove("active"));
    tab.classList.add("active");
    const target = tab.dataset.tab;
    consoleOutput.classList.toggle("hidden", target !== "console");
    document.getElementById("inputContainer").classList.toggle("hidden", target !== "input");
    document.getElementById("canvasContainer").classList.toggle("hidden", target !== "canvas");
  });
});

document.getElementById("checkBtn").addEventListener("click", () => {
  consoleOutput.classList.remove("error");
  try {
    const tokens = tokenize(editor.value);
    new Parser(tokens).parseProgram();
    statusBadge.textContent = "Compiled OK";
    statusBadge.className = "status-ok";
    consoleOutput.textContent = "✓ No syntax errors found.";
  } catch (err) {
    statusBadge.textContent = "Compile Error";
    statusBadge.className = "status-err";
    consoleOutput.classList.add("error");
    consoleOutput.textContent = err.message;
  }
});

document.getElementById("runBtn").addEventListener("click", () => {
  consoleOutput.classList.remove("error");
  consoleOutput.textContent = "";
  ctx.clearRect(0, 0, canvas.width, canvas.height);
  try {
    const tokens = tokenize(editor.value);
    const ast = new Parser(tokens).parseProgram();
    const lines = [];
    const rawInput = document.getElementById("customInput").value;
    const customInputLines = rawInput.length > 0 ? rawInput.split("\n") : [];
    executeProgram(
      ast,
      (msg) => lines.push(msg),
      (text, x, y) => {
        ctx.font = "bold 18px sans-serif";
        ctx.fillStyle = "#0f172a";
        ctx.fillText(text, x, y);
      },
      customInputLines
    );
    statusBadge.textContent = "Executed OK";
    statusBadge.className = "status-ok";
    consoleOutput.textContent = lines.join("\n") || "(Program finished with no console output)";
  } catch (err) {
    statusBadge.textContent = "Error";
    statusBadge.className = "status-err";
    consoleOutput.classList.add("error");
    consoleOutput.textContent = err.message;
  }
});

document.getElementById("clearBtn").addEventListener("click", () => {
  consoleOutput.textContent = "";
  ctx.clearRect(0, 0, canvas.width, canvas.height);
  statusBadge.textContent = "Ready";
  statusBadge.className = "status-idle";
});

// Load default example
editor.value = EXAMPLES.hello;
updateLineNumbers();
