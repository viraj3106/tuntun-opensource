 # Tuntun Programming Language — Official Handbook

**Tuntun** (`.tun`) is a readable, algorithm-style, statically checked programming language that runs on the Java Virtual Machine (JVM).

---

## 1. Core Rules
1. **Program Wrapper**: Every program **must** begin with `start` and end with `end`.
2. **Lowercase Keywords**: All keywords are strictly **lowercase** (`start`, `end`, `set`, `print`, `if`, `while`, etc.).
3. **No Semicolons**: Statements are separated by newlines.
4. **Comments**: Use `#` or `//` for single-line comments.
   ```
   # This is a comment
   // This is also a comment
   ```

---

## 2. Variables & Data Types
Tuntun infers types automatically (`int`, `float`, `string`, `boolean`, `list`).
```
start
  set age to 21
  set price to 99.5
  set name to "viraj"
  set active to true
  set items to [1, 2, 3]
end
```

---

## 3. Output & User Input
- **Print to Console**:
  ```
  print "Hello, World!"
  print add 5 and 6
  ```
- **Ask User Input**:
  ```
  ask "What is your name?" into user_name
  ask integer "Enter age:" into age
  ask decimal "Enter price:" into price
  ask text "Enter city:" into city
  ```
- **Type Conversion**:
  ```
  convert age to integer
  convert price to decimal
  convert age to string
  convert flag to boolean
  ```

---

## 4. Math & Arithmetic
| Operation | Syntax | Example | Result |
| :--- | :--- | :--- | :--- |
| Addition | `add <x> and <y>` | `add 5 and 6` | `11` |
| Subtraction | `subtract <x> from <y>` | `subtract 3 from 10` | `7` |
| Multiplication | `multiply <x> by <y>` | `multiply 4 by 5` | `20` |
| Division | `divide <x> by <y>` | `divide 20 by 4` | `5` |
| Remainder (Modulo) | `remainder of <x> divided by <y>` | `remainder of 10 divided by 3` | `1` |
| Power | `power <x> to <y>` | `power 2 to 5` | `32.0` |
| Square Root | `square root of <x>` | `square root of 16` | `4.0` |
| Absolute Value | `absolute of <x>` | `absolute of -42` | `42.0` |
| Round / Floor / Ceiling | `round <x>`, `floor of <x>`, `ceiling of <x>` | `round 3.6` | `4` |
| Minimum / Maximum | `minimum of <x> and <y>`, `maximum of <x> and <y>` | `minimum of 10 and 20` | `10.0` |

Expressions can be nested:
```
set result to add 10 and multiply 5 by 4
```

---

## 5. Comparisons & Logical Operators
### Comparisons
- `is greater than`
- `is less than`
- `is equal to`
- `is not equal to`
- `is greater than or equal to`
- `is less than or equal to`

### Logical Operators
- `and`
- `or`
- `not`

```
if x is greater than 0 and x is less than 10 {
  print "Single digit positive"
}
if not active {
  print "Inactive"
}
```

---

## 6. Conditionals (`if` / `else if` / `else`)
```
if score is greater than or equal to 90 {
  print "Grade A"
} else if score is greater than or equal to 50 {
  print "Pass"
} else {
  print "Try again"
}
```

---

## 7. Loops (`repeat`, `while`, `for each`)
- **Repeat N times**:
  ```
  repeat 5 times {
    print "Hello"
  }
  ```
- **While loop** (supports `break` and `continue`):
  ```
  set i to 0
  while i is less than 10 {
    if i is equal to 5 {
      break
    }
    print i
    set i to add i and 1
  }
  ```
- **For-Each loop**:
  ```
  set names to ["viraj", "tahir"]
  for each n in names {
    print n
  }
  ```

---

## 8. Functions & Recursion (`define` / `return`)
Functions have isolated local scope, so recursion works cleanly:
```
define fib(n) {
  if n is less than 2 {
    return n
  }
  return add fib(subtract 1 from n) and fib(subtract 2 from n)
}

print fib(10)
```

---

## 9. Lists, Stacks, Queues & Strings
- **Create a list**: `set nums to [10, 20, 30]`
- **Append (Push / Enqueue)**: `append 40 to nums`
- **Prepend (Insert at front)**: `prepend 0 to nums`
- **Pop (Stack LIFO — remove & return last)**: `pop from nums`
- **Dequeue (Queue FIFO — remove & return first)**: `dequeue from nums`
- **Get item** (works on lists and strings): `get item 0 from nums`
- **Set item**: `set item 1 of nums to 99`
- **Length** (works on lists and strings): `length of nums`
- **Sort / Reverse** (in-place): `sort nums`, `reverse nums`

### Advanced String Operations
- **Uppercase / Lowercase**: `uppercase "hello"`, `lowercase "HELLO"`
- **Split**: `split "a,b,c" by ","` → `["a", "b", "c"]`
- **Join**: `join ["a", "b"] with "-"` → `"a-b"`
- **Contains** (works on strings, lists, and maps): `contains "tun" in "tuntun"` → `true`
- **Trim**: `trim "  hello  "` → `"hello"`
- **Substring**: `substring of "hello tuntun" from 0 to 5` → `"hello"`
- **Replace**: `replace "tuntun" with "world" in "hello tuntun"` → `"hello world"`
- **Find** (returns index or `-1`): `find "tuntun" in "hello tuntun"` → `6`

---

## 9B. Hash Maps (Dictionaries)
- **Create an empty map**: `set scores to {}`
- **Put key-value pair**: `put "viraj" as 100 in scores`
- **Get value by key**: `get "viraj" from scores`
- **Check if key exists**: `has "viraj" in scores` → `true` / `false`

---

## 10. File I/O
- **Write to a file**:
  ```
  write "Hello Tuntun!" to file "notes.txt"
  ```
- **Read from a file**:
  ```
  read file "notes.txt" into content
  print content
  ```

---

## 11. Canvas / UI
Draw text at `(x, y)` coordinates in a Java Swing window (or HTML5 Canvas in the Online Compiler):
```
fix a word "viraj" at 100, 200
```

---

## 12. Running Tuntun (CLI & VS Code)
- **Check / Compile**: `.\tuntun.bat compile examples\hello.tun`
- **Run**: `.\tuntun.bat run examples\hello.tun`
- **VS Code**: Open any `.tun` file and press `Ctrl + Shift + B` to compile and run.
- **Online Compiler**: Open `online complier/index.html` in any browser.
