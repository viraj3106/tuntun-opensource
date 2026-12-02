package com.tuntun.vm;

import com.tuntun.compiler.Chunk;
import com.tuntun.compiler.Chunk.Instruction;
import com.tuntun.ui.CanvasWindow;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class VirtualMachine {
    private final Deque<Object> stack = new ArrayDeque<>();
    private final Deque<Integer> callStack = new ArrayDeque<>();
    private final Map<String, Object> globals = new HashMap<>();
    private final CanvasWindow canvas = new CanvasWindow();

    public void run(Chunk chunk) {
        List<Instruction> code = chunk.instructions();
        int ip = 0;

        while (ip < code.size()) {
            Instruction instr = code.get(ip++);
            switch (instr.op()) {
                case CONST -> stack.push(instr.operand());
                case LOAD -> {
                    String name = (String) instr.operand();
                    if (!globals.containsKey(name)) {
                        throw new RuntimeException("Runtime Error: Undefined variable '" + name + "'");
                    }
                    stack.push(globals.get(name));
                }
                case STORE -> {
                    String name = (String) instr.operand();
                    globals.put(name, stack.pop());
                }
                case ADD -> {
                    Object right = stack.pop();
                    Object left = stack.pop();
                    if (left instanceof String || right instanceof String) {
                        stack.push(String.valueOf(left) + String.valueOf(right));
                    } else if (left instanceof Integer l && right instanceof Integer r) {
                        stack.push(l + r);
                    } else {
                        stack.push(toDouble(left) + toDouble(right));
                    }
                }
                case SUB -> {
                    Object right = stack.pop();
                    Object left = stack.pop();
                    if (left instanceof Integer l && right instanceof Integer r) {
                        stack.push(l - r);
                    } else {
                        stack.push(toDouble(left) - toDouble(right));
                    }
                }
                case MUL -> {
                    Object right = stack.pop();
                    Object left = stack.pop();
                    if (left instanceof Integer l && right instanceof Integer r) {
                        stack.push(l * r);
                    } else {
                        stack.push(toDouble(left) * toDouble(right));
                    }
                }
                case DIV -> {
                    Object right = stack.pop();
                    Object left = stack.pop();
                    double rVal = toDouble(right);
                    if (rVal == 0.0) {
                        throw new RuntimeException("Runtime Error: Division by zero.");
                    }
                    if (left instanceof Integer l && right instanceof Integer r && l % r == 0) {
                        stack.push(l / r);
                    } else {
                        stack.push(toDouble(left) / rVal);
                    }
                }
                case CMP_GT -> {
                    double right = toDouble(stack.pop());
                    double left = toDouble(stack.pop());
                    stack.push(left > right);
                }
                case CMP_LT -> {
                    double right = toDouble(stack.pop());
                    double left = toDouble(stack.pop());
                    stack.push(left < right);
                }
                case CMP_EQ -> {
                    Object right = stack.pop();
                    Object left = stack.pop();
                    if (left instanceof Number && right instanceof Number) {
                        stack.push(toDouble(left) == toDouble(right));
                    } else {
                        stack.push(left.equals(right));
                    }
                }
                case JUMP -> ip = (int) instr.operand();
                case JUMP_IF_FALSE -> {
                    boolean cond = (boolean) stack.pop();
                    if (!cond) {
                        ip = (int) instr.operand();
                    }
                }
                case PRINT -> System.out.println(stack.pop());
                case FIX_WORD -> {
                    int y = ((Number) stack.pop()).intValue();
                    int x = ((Number) stack.pop()).intValue();
                    String text = String.valueOf(stack.pop());
                    canvas.fixWord(text, x, y);
                }
                case MAKE_LIST -> {
                    int count = (int) instr.operand();
                    List<Object> list = new ArrayList<>(count);
                    for (int i = 0; i < count; i++) {
                        list.add(stack.pop());
                    }
                    Collections.reverse(list);
                    stack.push(list);
                }
                case LIST_LEN -> {
                    @SuppressWarnings("unchecked")
                    List<Object> list = (List<Object>) stack.pop();
                    stack.push(list.size());
                }
                case LIST_GET -> {
                    int idx = ((Number) stack.pop()).intValue();
                    @SuppressWarnings("unchecked")
                    List<Object> list = (List<Object>) stack.pop();
                    stack.push(list.get(idx));
                }
                case CALL -> {
                    String fnName = (String) instr.operand();
                    Chunk.FunctionInfo fn = chunk.getFunction(fnName);
                    if (fn == null) {
                        throw new RuntimeException("Runtime Error: Undefined function '" + fnName + "'");
                    }
                    List<String> params = fn.params();
                    for (int i = params.size() - 1; i >= 0; i--) {
                        globals.put(params.get(i), stack.pop());
                    }
                    callStack.push(ip);
                    ip = fn.entryIp();
                }
                case RETURN -> ip = callStack.pop();
                case POP -> stack.pop();
                case ASK -> {
                    String prompt = String.valueOf(stack.pop());
                    System.out.print(prompt + " ");
                    java.util.Scanner scanner = new java.util.Scanner(System.in);
                    String input = scanner.hasNextLine() ? scanner.nextLine() : "";
                    globals.put((String) instr.operand(), input);
                }
                case READ_FILE -> {
                    String path = String.valueOf(stack.pop());
                    try {
                        String content = java.nio.file.Files.readString(java.nio.file.Path.of(path));
                        globals.put((String) instr.operand(), content);
                    } catch (java.io.IOException e) {
                        throw new RuntimeException("Runtime Error: Could not read file '" + path + "': " + e.getMessage());
                    }
                }
                case WRITE_FILE -> {
                    String path = String.valueOf(stack.pop());
                    String content = String.valueOf(stack.pop());
                    try {
                        java.nio.file.Files.writeString(java.nio.file.Path.of(path), content);
                    } catch (java.io.IOException e) {
                        throw new RuntimeException("Runtime Error: Could not write file '" + path + "': " + e.getMessage());
                    }
                }
                case HALT -> {
                    return;
                }
            }
        }
    }

    private double toDouble(Object val) {
        if (val instanceof Number n) {
            return n.doubleValue();
        }
        throw new RuntimeException("Runtime Error: Expected number, got " + val);
    }
}
