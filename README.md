# ⚡ Tuntun Programming Language

**Tuntun** (`.tun`) is a reliable, easy-to-understand, algorithm-style programming language that runs anywhere on the **Java Virtual Machine (JVM)** — and in any browser via the **Tuntun Online Compiler**.

---

## ✨ Quick Example
```
start
  set x to add 5 and 6
  print x

  define fib(n) {
    if n is less than 2 {
      return n
    }
    return add fib(subtract 1 from n) and fib(subtract 2 from n)
  }

  print fib(10)
end
```

---

## 🚀 Getting Started

### 1. Run Locally (Requires Java 17+)
```powershell
.\tuntun.bat compile examples\hello.tun
.\tuntun.bat run examples\hello.tun
```

### 2. Run Automated Tests
```powershell
.\test.bat
```

### 3. Online Compiler
Open `online complier/index.html` in any browser (or visit GitHub Pages once enabled).

---

## 📖 Documentation
- **[HANDBOOK.md](HANDBOOK.md)** — Complete syntax reference (variables, math, logic, loops, recursion, hash maps, stacks, queues, sorting, strings, file I/O, and canvas).
- **[vscode-tuntun/](vscode-tuntun/)** — VS Code syntax highlighting and `.tun` file icon theme.
