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
    private final Deque<Map<String, Object>> localScopes = new ArrayDeque<>();
    private final Deque<Integer> tryCatchStack = new ArrayDeque<>();
    private final Map<String, Object> globals = new HashMap<>();
    private final CanvasWindow canvas = new CanvasWindow();
    private static final int MAX_CALL_DEPTH = 1000;

    private java.nio.file.Path resolveSafePath(String rawPath) {
        java.nio.file.Path base = java.nio.file.Path.of("").toAbsolutePath().normalize();
        java.nio.file.Path target = base.resolve(rawPath).normalize();
        if (!target.startsWith(base)) {
            throw new RuntimeException("Security Error: Access denied outside workspace: '" + rawPath + "'");
        }
        return target;
    }

    private Object loadVar(String name) {
        if (!localScopes.isEmpty() && localScopes.peek().containsKey(name)) {
            return localScopes.peek().get(name);
        }
        if (globals.containsKey(name)) {
            return globals.get(name);
        }
        throw new RuntimeException("Runtime Error: Undefined variable '" + name + "'");
    }

    private void storeVar(String name, Object value) {
        if (!localScopes.isEmpty()) {
            localScopes.peek().put(name, value);
        } else {
            globals.put(name, value);
        }
    }

    public void run(Chunk chunk) {
        List<Instruction> code = chunk.instructions();
        int ip = 0;

        while (ip < code.size()) {
            Instruction instr = code.get(ip++);
            try {
            switch (instr.op()) {
                case CONST -> stack.push(instr.operand());
                case LOAD -> stack.push(loadVar((String) instr.operand()));
                case STORE -> storeVar((String) instr.operand(), stack.pop());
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
                case MOD -> {
                    int right = ((Number) stack.pop()).intValue();
                    int left = ((Number) stack.pop()).intValue();
                    if (right == 0) throw new RuntimeException("Runtime Error: Division by zero.");
                    stack.push(left % right);
                }
                case POWER -> {
                    double r = toDouble(stack.pop());
                    double l = toDouble(stack.pop());
                    stack.push(Math.pow(l, r));
                }
                case MIN -> {
                    double r = toDouble(stack.pop());
                    double l = toDouble(stack.pop());
                    stack.push(Math.min(l, r));
                }
                case MAX -> {
                    double r = toDouble(stack.pop());
                    double l = toDouble(stack.pop());
                    stack.push(Math.max(l, r));
                }
                case MATH_SQRT -> stack.push(Math.sqrt(toDouble(stack.pop())));
                case MATH_ABS -> stack.push(Math.abs(toDouble(stack.pop())));
                case MATH_ROUND -> stack.push((int) Math.round(toDouble(stack.pop())));
                case MATH_FLOOR -> stack.push((int) Math.floor(toDouble(stack.pop())));
                case MATH_CEIL -> stack.push((int) Math.ceil(toDouble(stack.pop())));
                case NOT -> stack.push(!((boolean) stack.pop()));
                case AND -> {
                    boolean right = (boolean) stack.pop();
                    boolean left = (boolean) stack.pop();
                    stack.push(left && right);
                }
                case OR -> {
                    boolean right = (boolean) stack.pop();
                    boolean left = (boolean) stack.pop();
                    stack.push(left || right);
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
                case CMP_NEQ -> {
                    Object right = stack.pop();
                    Object left = stack.pop();
                    if (left instanceof Number && right instanceof Number) {
                        stack.push(toDouble(left) != toDouble(right));
                    } else {
                        stack.push(!left.equals(right));
                    }
                }
                case CMP_GTE -> {
                    double right = toDouble(stack.pop());
                    double left = toDouble(stack.pop());
                    stack.push(left >= right);
                }
                case CMP_LTE -> {
                    double right = toDouble(stack.pop());
                    double left = toDouble(stack.pop());
                    stack.push(left <= right);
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
                    Object target = stack.pop();
                    if (target instanceof List<?> list) {
                        stack.push(list.get(idx));
                    } else if (target instanceof String s) {
                        stack.push(String.valueOf(s.charAt(idx)));
                    } else {
                        throw new RuntimeException("Runtime Error: Cannot index " + target);
                    }
                }
                case LIST_SET -> {
                    Object val = stack.pop();
                    int idx = ((Number) stack.pop()).intValue();
                    @SuppressWarnings("unchecked")
                    List<Object> list = (List<Object>) stack.pop();
                    list.set(idx, val);
                }
                case LIST_APPEND -> {
                    Object val = stack.pop();
                    @SuppressWarnings("unchecked")
                    List<Object> list = (List<Object>) stack.pop();
                    list.add(val);
                }
                case LIST_PREPEND -> {
                    Object val = stack.pop();
                    @SuppressWarnings("unchecked")
                    List<Object> list = (List<Object>) stack.pop();
                    list.add(0, val);
                }
                case LIST_POP -> {
                    @SuppressWarnings("unchecked")
                    List<Object> list = (List<Object>) stack.pop();
                    if (list.isEmpty()) throw new RuntimeException("Runtime Error: Cannot pop from empty list.");
                    stack.push(list.remove(list.size() - 1));
                }
                case LIST_DEQUEUE -> {
                    @SuppressWarnings("unchecked")
                    List<Object> list = (List<Object>) stack.pop();
                    if (list.isEmpty()) throw new RuntimeException("Runtime Error: Cannot dequeue from empty list.");
                    stack.push(list.remove(0));
                }
                case LIST_SORT -> {
                    @SuppressWarnings("unchecked")
                    List<Object> list = (List<Object>) stack.pop();
                    list.sort((a, b) -> {
                        if (a instanceof Number n1 && b instanceof Number n2) {
                            return Double.compare(n1.doubleValue(), n2.doubleValue());
                        }
                        return String.valueOf(a).compareTo(String.valueOf(b));
                    });
                }
                case LIST_REVERSE -> {
                    @SuppressWarnings("unchecked")
                    List<Object> list = (List<Object>) stack.pop();
                    Collections.reverse(list);
                }
                case MAKE_MAP -> stack.push(new HashMap<Object, Object>());
                case MAP_PUT -> {
                    Object val = stack.pop();
                    Object key = stack.pop();
                    @SuppressWarnings("unchecked")
                    Map<Object, Object> map = (Map<Object, Object>) stack.pop();
                    map.put(key, val);
                }
                case MAP_GET -> {
                    Object key = stack.pop();
                    @SuppressWarnings("unchecked")
                    Map<Object, Object> map = (Map<Object, Object>) stack.pop();
                    if (!map.containsKey(key)) throw new RuntimeException("Runtime Error: Key not found: " + key);
                    stack.push(map.get(key));
                }
                case MAP_HAS -> {
                    Object key = stack.pop();
                    @SuppressWarnings("unchecked")
                    Map<Object, Object> map = (Map<Object, Object>) stack.pop();
                    stack.push(map.containsKey(key));
                }
                case STR_UPPER -> stack.push(String.valueOf(stack.pop()).toUpperCase());
                case STR_LOWER -> stack.push(String.valueOf(stack.pop()).toLowerCase());
                case STR_TRIM -> stack.push(String.valueOf(stack.pop()).trim());
                case STR_SUB -> {
                    int end = ((Number) stack.pop()).intValue();
                    int start = ((Number) stack.pop()).intValue();
                    String s = String.valueOf(stack.pop());
                    stack.push(s.substring(start, end));
                }
                case STR_REPLACE -> {
                    String newStr = String.valueOf(stack.pop());
                    String oldStr = String.valueOf(stack.pop());
                    String target = String.valueOf(stack.pop());
                    stack.push(target.replace(oldStr, newStr));
                }
                case FIND -> {
                    Object needle = stack.pop();
                    Object haystack = stack.pop();
                    if (haystack instanceof List<?> list) {
                        stack.push(list.indexOf(needle));
                    } else if (haystack instanceof String s) {
                        stack.push(s.indexOf(String.valueOf(needle)));
                    } else {
                        stack.push(-1);
                    }
                }
                case STR_SPLIT -> {
                    String delim = String.valueOf(stack.pop());
                    String str = String.valueOf(stack.pop());
                    List<Object> parts = new ArrayList<>();
                    for (String p : str.split(java.util.regex.Pattern.quote(delim), -1)) parts.add(p);
                    stack.push(parts);
                }
                case STR_JOIN -> {
                    String delim = String.valueOf(stack.pop());
                    @SuppressWarnings("unchecked")
                    List<Object> list = (List<Object>) stack.pop();
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < list.size(); i++) {
                        if (i > 0) sb.append(delim);
                        sb.append(list.get(i));
                    }
                    stack.push(sb.toString());
                }
                case CONTAINS -> {
                    Object needle = stack.pop();
                    Object haystack = stack.pop();
                    if (haystack instanceof List<?> list) {
                        stack.push(list.contains(needle));
                    } else if (haystack instanceof String s) {
                        stack.push(s.contains(String.valueOf(needle)));
                    } else if (haystack instanceof Map<?, ?> map) {
                        stack.push(map.containsKey(needle));
                    } else {
                        stack.push(false);
                    }
                }
                case LEN -> {
                    Object target = stack.pop();
                    if (target instanceof List<?> list) {
                        stack.push(list.size());
                    } else if (target instanceof String s) {
                        stack.push(s.length());
                    } else {
                        throw new RuntimeException("Runtime Error: Cannot get length of " + target);
                    }
                }
                case CALL -> {
                    if (callStack.size() >= MAX_CALL_DEPTH) {
                        throw new RuntimeException("Security Error: Maximum recursion depth (" + MAX_CALL_DEPTH + ") exceeded.");
                    }
                    String fnName = (String) instr.operand();
                    Chunk.FunctionInfo fn = chunk.getFunction(fnName);
                    if (fn == null) {
                        throw new RuntimeException("Runtime Error: Undefined function '" + fnName + "'");
                    }
                    Map<String, Object> frame = new HashMap<>();
                    List<String> params = fn.params();
                    for (int i = params.size() - 1; i >= 0; i--) {
                        frame.put(params.get(i), stack.pop());
                    }
                    localScopes.push(frame);
                    callStack.push(ip);
                    ip = fn.entryIp();
                }
                case RETURN -> {
                    localScopes.pop();
                    ip = callStack.pop();
                }
                case POP -> stack.pop();
                case ASK -> {
                    String prompt = String.valueOf(stack.pop());
                    System.out.print(prompt + " ");
                    java.util.Scanner scanner = new java.util.Scanner(System.in);
                    String input = scanner.hasNextLine() ? scanner.nextLine() : "";
                    String[] parts = ((String) instr.operand()).split(":", 2);
                    String varName = parts[0];
                    String targetType = parts.length > 1 ? parts[1] : "string";
                    Object val = switch (targetType) {
                        case "integer" -> Integer.parseInt(input.trim());
                        case "decimal" -> Double.parseDouble(input.trim());
                        default -> input;
                    };
                    storeVar(varName, val);
                }
                case CONVERT -> {
                    String[] parts = ((String) instr.operand()).split(":", 2);
                    String varName = parts[0];
                    String targetType = parts[1];
                    Object cur = loadVar(varName);
                    Object converted = switch (targetType) {
                        case "integer" -> (cur instanceof Number n) ? n.intValue() : Integer.parseInt(String.valueOf(cur).trim());
                        case "decimal" -> (cur instanceof Number n) ? n.doubleValue() : Double.parseDouble(String.valueOf(cur).trim());
                        case "boolean" -> Boolean.parseBoolean(String.valueOf(cur).trim());
                        default -> String.valueOf(cur);
                    };
                    storeVar(varName, converted);
                }
                case READ_FILE -> {
                    String path = String.valueOf(stack.pop());
                    try {
                        String content = java.nio.file.Files.readString(resolveSafePath(path));
                        storeVar((String) instr.operand(), content);
                    } catch (java.io.IOException e) {
                        throw new RuntimeException("Runtime Error: Could not read file '" + path + "': " + e.getMessage());
                    }
                }
                case WRITE_FILE -> {
                    String path = String.valueOf(stack.pop());
                    String content = String.valueOf(stack.pop());
                    try {
                        java.nio.file.Files.writeString(resolveSafePath(path), content);
                    } catch (java.io.IOException e) {
                        throw new RuntimeException("Runtime Error: Could not write file '" + path + "': " + e.getMessage());
                    }
                }
                case DRAW_CIRCLE -> {
                    int size = ((Number) stack.pop()).intValue();
                    int y = ((Number) stack.pop()).intValue();
                    int x = ((Number) stack.pop()).intValue();
                    canvas.drawCircle(x, y, size);
                }
                case DRAW_BOX -> {
                    int h = ((Number) stack.pop()).intValue();
                    int w = ((Number) stack.pop()).intValue();
                    int y = ((Number) stack.pop()).intValue();
                    int x = ((Number) stack.pop()).intValue();
                    canvas.drawBox(x, y, w, h);
                }
                case SET_COLOR -> canvas.setColor(String.valueOf(stack.pop()));
                case WAIT -> {
                    long ms = (long) (toDouble(stack.pop()) * 1000);
                    try { Thread.sleep(ms); } catch (InterruptedException ignored) {}
                }
                case FETCH -> {
                    String url = String.valueOf(stack.pop());
                    if (!url.startsWith("http://") && !url.startsWith("https://")) {
                        throw new RuntimeException("Security Error: Only http:// and https:// URLs are allowed.");
                    }
                    try {
                        var client = java.net.http.HttpClient.newBuilder()
                            .connectTimeout(java.time.Duration.ofSeconds(10)).build();
                        var req = java.net.http.HttpRequest.newBuilder(java.net.URI.create(url))
                            .timeout(java.time.Duration.ofSeconds(10)).GET().build();
                        var res = client.send(req, java.net.http.HttpResponse.BodyHandlers.ofString());
                        storeVar((String) instr.operand(), res.body());
                    } catch (Exception e) {
                        throw new RuntimeException("Runtime Error: Fetch failed for '" + url + "': " + e.getMessage());
                    }
                }
                case POST -> {
                    String url = String.valueOf(stack.pop());
                    String body = String.valueOf(stack.pop());
                    if (!url.startsWith("http://") && !url.startsWith("https://")) {
                        throw new RuntimeException("Security Error: Only http:// and https:// URLs are allowed.");
                    }
                    try {
                        var client = java.net.http.HttpClient.newBuilder()
                            .connectTimeout(java.time.Duration.ofSeconds(10)).build();
                        var req = java.net.http.HttpRequest.newBuilder(java.net.URI.create(url))
                            .header("Content-Type", "application/json")
                            .timeout(java.time.Duration.ofSeconds(10))
                            .POST(java.net.http.HttpRequest.BodyPublishers.ofString(body)).build();
                        var res = client.send(req, java.net.http.HttpResponse.BodyHandlers.ofString());
                        storeVar((String) instr.operand(), res.body());
                    } catch (Exception e) {
                        throw new RuntimeException("Runtime Error: Post failed for '" + url + "': " + e.getMessage());
                    }
                }
                case TRY_BEGIN -> tryCatchStack.push((int) instr.operand());
                case TRY_END -> { if (!tryCatchStack.isEmpty()) tryCatchStack.pop(); }
                case RANDOM_BETWEEN -> {
                    int max = ((Number) stack.pop()).intValue();
                    int min = ((Number) stack.pop()).intValue();
                    stack.push(java.util.concurrent.ThreadLocalRandom.current().nextInt(min, max + 1));
                }
                case CURRENT_DATE -> stack.push(java.time.LocalDate.now().toString());
                case CURRENT_TIME -> stack.push(java.time.LocalTime.now().withNano(0).toString());
                case HALT -> {
                    return;
                }
            }
            } catch (RuntimeException ex) {
                if (!tryCatchStack.isEmpty()) {
                    stack.push(ex.getMessage());
                    ip = tryCatchStack.pop();
                } else {
                    throw ex;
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
