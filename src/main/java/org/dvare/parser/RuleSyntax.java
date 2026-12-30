package org.dvare.parser;

import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.operation.OperationType;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;

import static org.dvare.expression.operation.OperationType.*;

/** Check delimiters and missing operands before dispatching to individual operations. */
final class RuleSyntax {
    private static final Map<String, OperationType> TYPES = new HashMap<>();
    private static final EnumSet<OperationType> BINARY = EnumSet.of(AND, OR, IMPLIES, EQUAL, NOT_EQUAL,
            LESS, LESS_EQUAL, GREATER, GREATER_EQUAL, IN, NOT_IN, BETWEEN, ADD, SUBTRACT, MUL, DIVIDE,
            POWER, MIN, MAX, ASSIGN, TERNARY);
    private static final EnumSet<OperationType> NEEDS_VALUE = EnumSet.of(IF, THEN, ELSE, NOT, BINDING);
    private static final EnumSet<OperationType> CLOSERS = EnumSet.of(RIGHT_END, LIST_END, ENDIF);

    static {
        for (OperationType type : OperationType.values()) {
            for (String token : type.getTokens()) {
                TYPES.put(token, type);
            }
        }
        NEEDS_VALUE.addAll(BINARY);
    }

    private RuleSyntax() {}

    /** Check matching tokens, e.g. IF must be followed by THEN and ENDIF. */
    static void validate(String[] tokens) throws ExpressionParseException {
        Deque<OperationType> expected = new ArrayDeque<>();
        OperationType previous = null;
        for (int i = 0; i < tokens.length; i++) {
            OperationType type = TYPES.get(tokens[i]);
            if (NEEDS_VALUE.contains(previous) && (CLOSERS.contains(type) || BINARY.contains(type)
                    || type == THEN || type == ELSE || type == SEPARATOR)) {
                throw new ExpressionParseException("Expected a value after " + tokens[i - 1]).atToken(i);
            }
            if (type == PRIORITY_START) {
                expected.push(RIGHT_END);
            } else if (type == LIST_START) {
                expected.push(LIST_END);
            } else if (type == CASE) {
                expected.push(CASE);
            } else if (expected.peek() == CASE && OperationType.closesCase(tokens[i])) {
                expected.pop();
            } else if (type == IF) {
                if (previous == ELSE && expected.peek() == ENDIF) {
                    expected.pop();
                }
                expected.push(THEN);
            } else if (type == THEN && expected.peek() != CASE) {
                if (expected.poll() != THEN) {
                    throw new ExpressionParseException("Unexpected THEN").atToken(i);
                }
                expected.push(ENDIF);
            } else if (type == ELSE && expected.peek() != CASE && expected.peek() != ENDIF) {
                throw new ExpressionParseException("Unexpected ELSE").atToken(i);
            } else if (CLOSERS.contains(type) && expected.poll() != type) {
                throw new ExpressionParseException("Unexpected " + tokens[i]).atToken(i);
            }
            previous = type;
        }
        if (NEEDS_VALUE.contains(previous)) {
            throw new ExpressionParseException("Expected a value after " + tokens[tokens.length - 1]).atToken(tokens.length);
        }
        if (!expected.isEmpty()) {
            String closing = expected.peek() == CASE ? "ENDCASE" : expected.peek().getTokens().get(0);
            throw new ExpressionParseException("Expected " + closing).atToken(tokens.length);
        }
    }
}
