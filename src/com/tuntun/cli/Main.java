package com.tuntun.cli;

import com.tuntun.ast.Stmt;
import com.tuntun.compiler.BytecodeCompiler;
import com.tuntun.compiler.Chunk;
import com.tuntun.lexer.Lexer;
import com.tuntun.lexer.Token;
import com.tuntun.parser.Parser;
import com.tuntun.typechecker.TypeChecker;
import com.tuntun.vm.VirtualMachine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Scanner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Main {
    private static final Pattern LOC_PATTERN = Pattern.compile("at (\\d+):(\\d+)");

    public static void main(String[] args) {
        if (args.length >= 1 && args[0].equals("repl")) {
            runRepl();
            return;
        }

        if (args.length < 2 || (!args[0].equals("run") && !args[0].equals("check"))) {
            System.out.println("Usage: tuntun <run|check|repl> [file.tun]");
            System.exit(1);
        }

        String source = "";
        try {
            source = Files.readString(Path.of(args[1]));
            List<Token> tokens = new Lexer(source).tokenize();
            List<Stmt> ast = new Parser(tokens).parseProgram();
            new TypeChecker().check(ast);
            Chunk chunk = new BytecodeCompiler().compile(ast);
            if (args[0].equals("run")) {
                new VirtualMachine().run(chunk);
            }
        } catch (Exception e) {
            printFormattedError(source, e.getMessage());
            System.exit(1);
        }
    }

    private static void runRepl() {
        System.out.println("Tuntun REPL v0.2 (type 'exit' to quit)");
        Scanner scanner = new Scanner(System.in);
        VirtualMachine vm = new VirtualMachine();
        TypeChecker checker = new TypeChecker();

        while (true) {
            System.out.print("tuntun> ");
            if (!scanner.hasNextLine()) break;
            String line = scanner.nextLine().trim();
            if (line.equals("exit") || line.equals("quit")) break;
            if (line.isEmpty()) continue;

            String wrapped = "start\n" + line + "\nend";
            try {
                List<Token> tokens = new Lexer(wrapped).tokenize();
                List<Stmt> ast = new Parser(tokens).parseProgram();
                checker.check(ast);
                Chunk chunk = new BytecodeCompiler().compile(ast);
                vm.run(chunk);
            } catch (Exception e) {
                System.err.println(e.getMessage());
            }
        }
    }

    private static void printFormattedError(String source, String message) {
        System.err.println(message);
        if (source == null || source.isEmpty() || message == null) return;
        Matcher m = LOC_PATTERN.matcher(message);
        if (m.find()) {
            int lineNum = Integer.parseInt(m.group(1));
            int colNum = Integer.parseInt(m.group(2));
            String[] lines = source.split("\\R", -1);
            if (lineNum >= 1 && lineNum <= lines.length) {
                String srcLine = lines[lineNum - 1];
                System.err.println("  " + lineNum + " | " + srcLine);
                String prefix = "  " + " ".repeat(String.valueOf(lineNum).length()) + " | ";
                int spaces = Math.max(0, colNum - 1);
                System.err.println(prefix + " ".repeat(spaces) + "^");
            }
        }
    }
}
