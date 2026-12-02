package com.tuntun.compiler;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Chunk {
    public record Instruction(OpCode op, Object operand) {
        @Override
        public String toString() {
            return operand == null ? op.name() : op.name() + " " + operand;
        }
    }

    public record FunctionInfo(int entryIp, List<String> params) {}

    private final List<Instruction> code = new ArrayList<>();
    private final Map<String, FunctionInfo> functions = new HashMap<>();

    public void registerFunction(String name, int entryIp, List<String> params) {
        functions.put(name, new FunctionInfo(entryIp, params));
    }

    public FunctionInfo getFunction(String name) {
        return functions.get(name);
    }

    public int emit(OpCode op) {
        return emit(op, null);
    }

    public int emit(OpCode op, Object operand) {
        code.add(new Instruction(op, operand));
        return code.size() - 1;
    }

    public void patch(int index, int target) {
        Instruction old = code.get(index);
        code.set(index, new Instruction(old.op(), target));
    }

    public int size() {
        return code.size();
    }

    public List<Instruction> instructions() {
        return code;
    }
}
