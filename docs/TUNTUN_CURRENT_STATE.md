# Tuntun Current State (Phase 0 Audit)

## 1. Repository Architecture
- **Core Compiler & VM (Java 21)**: `src/com/tuntun/`
  - `lexer/` (`TokenType.java`, `Token.java`, `Lexer.java`) — Case-sensitive lowercase keyword tokenizer with line/column tracking.
  - `ast/` (`Expr.java`, `Stmt.java`) — Sealed Java records for expressions and statements.
  - `parser/` (`Parser.java`) — Recursive-descent parser for `start ... end` programs.
  - `typechecker/` (`Type.java`, `TypeChecker.java`) — Static type checker with local type inference.
  - `compiler/` (`OpCode.java`, `Chunk.java`, `BytecodeCompiler.java`) — Stack-based bytecode compiler.
  - `vm/` (`VirtualMachine.java`) — Stack-based VM with isolated `localScopes` for recursion.
  - `ui/` (`CanvasWindow.java`) — Swing window for `fix a word "..." at x, y`.
  - `cli/` (`Main.java`) — CLI supporting `check` and `run`.
- **Online Compiler (Browser)**: `online complier/` (`index.html`, `style.css`, `tuntun-engine.js`)
  - Independent JS lexer, recursive-descent parser, and AST interpreter with Console Output, Custom Input, and HTML5 Canvas tabs.
- **Tooling & Docs**: `tuntun.jar`, `tuntun.bat`, `test.bat`, `HANDBOOK.md`, `README.md`, `vscode-tuntun/`.

## 2. Baseline Test Results
- `test.bat` runs `hello.tun`, `stress_test.tun`, `real_world.tun`, `algorithms.tun`, and `data_structures.tun`.
- **Known Baseline Issues**:
  1. `real_world.tun` had a parse error on `for each item in numbers` because `item` is a reserved keyword (`TokenType.ITEM`).
  2. `ask` in `tuntun-engine.js` auto-converts numeric strings to numbers, whereas `ask` in `VirtualMachine.java` stores raw strings; explicit `ask integer` / `convert a to integer` is not yet implemented.
  3. `else if`, `is not equal to`, `is greater than or equal to`, `is less than or equal to`, `power`, `square root`, `trim`, `substring`, `replace`, `try/catch` are not yet implemented.
