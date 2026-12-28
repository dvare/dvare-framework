package org.dvare.expression.operation.list;

import org.dvare.exceptions.parser.ExpressionParseException;

import java.util.ArrayList;
import java.util.List;

public final class TupleArguments {
    private TupleArguments() {}

    public record Argument(int start, int end) {
        int size() {
            return end - start;
        }
    }

    public record Call(List<Argument> arguments, int end) {}

    public static Call read(String[] tokens, int opening) throws ExpressionParseException {
        if (opening >= tokens.length || !"(".equals(tokens[opening])) {
            throw new ExpressionParseException("Expected (").atToken(opening);
        }
        List<Argument> arguments = new ArrayList<>();
        int start = opening + 1;
        int depth = 0;
        for (int index = start; index < tokens.length; index++) {
            String token = tokens[index];
            if (depth == 0 && (")".equals(token) || ",".equals(token))) {
                if (index > start) {
                    arguments.add(new Argument(start, index));
                } else if (index != opening + 1 || ",".equals(token)) {
                    throw new ExpressionParseException("Expected an argument").atToken(index);
                }
                if (")".equals(token)) {
                    return new Call(arguments, index);
                }
                start = index + 1;
            } else if ("(".equals(token) || "[".equals(token)) {
                depth++;
            } else if (")".equals(token) || "]".equals(token)) {
                depth--;
            }
        }
        throw new ExpressionParseException("Expected )").atToken(tokens.length);
    }
}
