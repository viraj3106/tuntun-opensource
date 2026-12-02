# Tuntun Implementation Plan (Phased Evolution)

- **Phase 0 (Complete)**: Repository audit, baseline test run, and compatibility documentation.
- **Phase 1 (Core & Parser Fixes)**:
  - Fix context-sensitive keywords (`item` in `for each item`) so valid variable names work.
  - Add `else if`, `is not equal to`, `is greater than or equal to`, `is less than or equal to`.
- **Phase 2 (Type System & Conversions)**:
  - Add `ask integer`, `ask decimal`, `ask text` (keeping `ask "..."` as string for backward compatibility).
  - Add `convert <x> to integer|decimal|string|boolean` and `type of <x>`.
- **Phase 3 (Arithmetic & String Stdlib)**:
  - Add `power`, `square root of`, `absolute of`, `round`, `floor of`, `ceiling of`, `minimum of`, `maximum of`.
  - Add `trim`, `substring`, `replace`, `find`, `starts with`, `ends with`, `count`.
- **Phase 4 (Collections, DSA & Error Handling)**:
  - Add Sets, `try { } catch { }`, and regression test suite for all 8 acceptance programs.
