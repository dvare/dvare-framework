package org.dvare.parser;

import org.dvare.binding.model.ContextsBinding;
import org.dvare.binding.model.TypeBinding;
import org.dvare.config.ConfigurationRegistry;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.dvare.expression.RuleProgram;
import org.dvare.expression.RuleProgram.Definition;
import org.dvare.expression.RuleProgram.Parameter;
import org.dvare.expression.datatype.DataType;
import org.dvare.expression.operation.list.TupleArguments;

import java.util.ArrayList;
import java.util.List;

/** Compile leading FUNCTION declarations in order, before the result expression. */
public final class FunctionDeclarations {
    private final ConfigurationRegistry registry;
    private final ExpressionParser parser;
    private final List<Definition> definitions = new ArrayList<>();

    FunctionDeclarations(ConfigurationRegistry registry) {
        this.registry = registry;
        parser = new ExpressionParser(registry);
    }

    /** Compile a complete set of declarations in a private scope before publishing any names. */
    public static ConfigurationRegistry compile(String source, ConfigurationRegistry registry)
            throws ExpressionParseException {
        if (source == null || source.isBlank()) {
            throw new ExpressionParseException("Expected FUNCTION").atPosition(0);
        }
        List<Integer> offsets = new ArrayList<>();
        String[] tokens = ExpressionTokenizer.tokenize(source, offsets, registry::isRegisteredFunction);
        offsets.add(source.length());
        try {
            RuleSyntax.validate(tokens);
            FunctionDeclarations scope = new FunctionDeclarations(registry.child());
            int end = scope.readDeclarations(tokens, new ContextsBinding(offsets));
            if (end == 0 || end != tokens.length) {
                throw new ExpressionParseException("Expected FUNCTION").atToken(end);
            }
            return scope.registry;
        } catch (ExpressionParseException error) {
            throw error.atPosition(offsets.get(Math.min(error.tokenIndexOr(0), tokens.length)));
        }
    }

    /** Parse local declarations followed by the rule that uses them. */
    RuleProgram parse(String[] tokens, ContextsBinding inputs) throws ExpressionParseException {
        int pos = readDeclarations(tokens, inputs);
        return new RuleProgram(definitions, parser.parseArgument(tokens, pos, tokens.length, inputs));
    }

    /** A body sees its parameters and earlier functions, preventing recursive call cycles. */
    private int readDeclarations(String[] tokens, ContextsBinding inputs) throws ExpressionParseException {
        int pos = 0;
        while (pos < tokens.length && "FUNCTION".equals(tokens[pos])) {
            String name = identifier(tokens, pos + 1);
            TupleArguments.Call signature = TupleArguments.read(tokens, pos + 2);
            TypeBinding types = new TypeBinding();
            List<Parameter> parameters = new ArrayList<>();
            for (TupleArguments.Argument argument : signature.arguments()) {
                int start = argument.start();
                String[] parts = tokens[start].split(":", 2);
                if (parts.length != 2 || argument.end() != start + 1 || types.containsKey(parts[0])
                        || !validName(parts[0]) || parts[0].equals(name)) {
                    throw new ExpressionParseException("Expected a unique name:Type parameter").atToken(start);
                }
                try {
                    DataType type = DataType.valueOf(parts[1]);
                    types.addTypes(parts[0], type);
                    parameters.add(new Parameter(parts[0], type));
                } catch (IllegalArgumentException error) {
                    throw new ExpressionParseException("Unknown parameter type " + parts[1]).atToken(start);
                }
            }
            int start = signature.end() + 1;
            pos = start;
            while (pos < tokens.length && !"ENDFUNCTION".equals(tokens[pos])) {
                pos++;
            }
            if (pos == tokens.length) {
                throw new ExpressionParseException("Expected ENDFUNCTION").atToken(pos);
            }
            ContextsBinding scope = inputs.nestedScope();
            scope.addContext("self", types);
            Expression body = parser.parseArgument(tokens, start, pos, scope);
            Definition definition = new Definition(name, List.copyOf(parameters), body);
            definitions.add(definition);
            registry.define(definition);
            pos++;
            if (pos < tokens.length && ";".equals(tokens[pos])) {
                pos++;
            }
        }
        return pos;
    }

    private String identifier(String[] tokens, int index) throws ExpressionParseException {
        if (index >= tokens.length || !validName(tokens[index])) {
            throw new ExpressionParseException("Expected a new function name").atToken(index);
        }
        return tokens[index];
    }

    private boolean validName(String name) {
        return name.matches("[a-zA-Z_][a-zA-Z_0-9]*") && !registry.isOperationSymbol(name)
                && !registry.getFunctionNames().contains(name)
                && !List.of("true", "false", "null", "FUNCTION", "ENDFUNCTION").contains(name);
    }
}
