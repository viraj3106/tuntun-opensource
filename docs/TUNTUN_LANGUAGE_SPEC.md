# Tuntun Language Specification (Baseline v0.1)

- **Program Structure**: `start` ... `end`, lowercase keywords, newline-separated statements, `#` and `//` comments, `{ }` blocks.
- **Variables**: `set <name> to <expr>`
- **I/O**: `print <expr>`, `ask <prompt> into <var>`, `read file <path> into <var>`, `write <expr> to file <path>`
- **Arithmetic**: `add ... and ...`, `subtract ... from ...`, `multiply ... by ...`, `divide ... by ...`, `remainder of ... divided by ...`
- **Logic & Comparisons**: `is greater than`, `is less than`, `is equal to`, `and`, `or`, `not`
- **Control Flow**: `if ... { } else { }`, `while ... { }`, `repeat ... times { }`, `for each ... in ... { }`, `break`, `continue`
- **Functions**: `define name(params) { }`, `return <expr>`, `name(args)`
- **Collections & Strings**: `[1, 2, 3]`, `append`, `prepend`, `pop`, `dequeue`, `get item`, `set item`, `length of`, `sort`, `reverse`, `{}`, `put`, `get`, `has`, `uppercase`, `lowercase`, `split`, `join`, `contains`
- **Canvas**: `fix a word <text> at <x>, <y>`
