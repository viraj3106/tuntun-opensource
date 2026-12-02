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
  define square(n) {
    return multiply n by n
  }

  set numbers to [1, 2, 3, 4, 5]
  for each item in numbers {
    print square(item)
  }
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
  "if", "else", "is", "greater", "less", "equal", "than",
  "repeat", "times", "for", "each", "in", "define", "return", "true", "false"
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
    if (/[0-9]/.test(c)) {
      const startCol = col;
      let num = "";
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
    if (this.check("IDENTIFIER") || this.check("A")) return this.advance();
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
      const prompt = this.expr();
      this.consume("INTO", "Expected 'into' after ask prompt.");
      const name = this.consumeVar("Expected variable name.").lexeme;
      return { type: "Ask", prompt, name };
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
        this.consume("{", "Expected '{' after 'else'.");
        elseB = this.block();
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

  expr() {
    const left = this.arith();
    if (this.match("IS")) {
      let op;
      if (this.match("GREATER")) { this.consume("THAN", "Expected 'than'."); op = ">"; }
      else if (this.match("LESS")) { this.consume("THAN", "Expected 'than'."); op = "<"; }
      else if (this.match("EQUAL")) { this.consume("TO", "Expected 'to'."); op = "=="; }
      else throw new Error("Parse Error: Expected 'greater than', 'less than', or 'equal to'.");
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

function executeProgram(stmts, onPrint, onFixWord) {
  const vars = {};
  const funcs = {};

  function evalExpr(e) {
    switch (e.type) {
      case "Lit": return e.value;
      case "Var":
        if (!(e.name in vars)) throw new Error(`Runtime Error: Undefined variable '${e.name}'.`);
        return vars[e.name];
      case "List": return e.elements.map(evalExpr);
      case "Bin": {
        const l = evalExpr(e.left), r = evalExpr(e.right);
        if (e.op === "+") return l + r;
        if (e.op === "-") return l - r;
        if (e.op === "*") return l * r;
        if (e.op === "/") { if (r === 0) throw new Error("Runtime Error: Division by zero."); return l / r; }
      }
      case "Cmp": {
        const l = evalExpr(e.left), r = evalExpr(e.right);
        if (e.op === ">") return l > r;
        if (e.op === "<") return l < r;
        return l === r;
      }
      case "Call": {
        const fn = funcs[e.name];
        if (!fn) throw new Error(`Runtime Error: Undefined function '${e.name}'.`);
        const args = e.args.map(evalExpr);
        fn.params.forEach((p, idx) => { vars[p] = args[idx]; });
        try { runBlock(fn.body); } catch (sig) { if (sig instanceof ReturnSignal) return sig.value; throw sig; }
        return 0;
      }
    }
  }

  function runBlock(list) {
    for (const s of list) {
      switch (s.type) {
        case "Set": vars[s.name] = evalExpr(s.value); break;
        case "Print": onPrint(String(evalExpr(s.value))); break;
        case "FixWord": onFixWord(String(evalExpr(s.text)), Number(evalExpr(s.x)), Number(evalExpr(s.y))); break;
        case "Ask": vars[s.name] = window.prompt(String(evalExpr(s.prompt))) || ""; break;
        case "If": if (evalExpr(s.cond)) runBlock(s.thenB); else if (s.elseB) runBlock(s.elseB); break;
        case "Repeat": { const n = evalExpr(s.count); for (let i = 0; i < n; i++) runBlock(s.body); break; }
        case "ForEach": { const arr = evalExpr(s.iterable); for (const item of arr) { vars[s.varName] = item; runBlock(s.body); } break; }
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
    const isCanvas = tab.dataset.tab === "canvas";
    consoleOutput.classList.toggle("hidden", isCanvas);
    document.getElementById("canvasContainer").classList.toggle("hidden", !isCanvas);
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
    executeProgram(
      ast,
      (msg) => lines.push(msg),
      (text, x, y) => {
        ctx.font = "bold 18px sans-serif";
        ctx.fillStyle = "#0f172a";
        ctx.fillText(text, x, y);
      }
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
