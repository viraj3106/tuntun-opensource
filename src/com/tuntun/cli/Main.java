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

public class Main {
    public static void main(String[] args) {
        if (args.length < 2 || (!args[0].equals("run") && !args[0].equals("check"))) {
            System.out.println("Usage: java -cp out com.tuntun.cli.Main <run|check> <file.tun>");
            System.exit(1);
        }

        try {
            String source = Files.readString(Path.of(args[1]));
            List<Token> tokens = new Lexer(source).tokenize();
            List<Stmt> ast = new Parser(tokens).parseProgram();
            new TypeChecker().check(ast);
            Chunk chunk = new BytecodeCompiler().compile(ast);
            if (args[0].equals("run")) {
                new VirtualMachine().run(chunk);
            }
        } catch (Exception e) {
            System.err.println(e.getMessage());
            System.exit(1);
        }
    }
}
