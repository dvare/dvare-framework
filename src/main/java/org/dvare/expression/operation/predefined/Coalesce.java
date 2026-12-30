package org.dvare.expression.operation.predefined;

import org.dvare.annotations.Operation;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.operation.OperationType;
import org.dvare.expression.operation.list.TupleArguments;
import org.dvare.parser.ExpressionParser;

import java.util.Stack;

@Operation(type = OperationType.COALESCE)
public class Coalesce extends ValueOperation {
    public Coalesce() {
        super(OperationType.COALESCE, 1);
    }

    /** Accept coalesce(value, fallback) as well as value -> coalesce(fallback). */
    @Override
    public Integer parse(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts)
            throws ExpressionParseException {
        if ("??".equals(tokens[pos])) {
            if (stack.empty()) {
                throw new ExpressionParseException("Expected a value before ??").atToken(pos);
            }
            leftOperand = stack.pop();
            int end = fallbackEnd(tokens, pos + 1);
            ExpressionParser parser = new ExpressionParser(configurationRegistry);
            rightOperand.add(parser.parseArgument(tokens, pos + 1, end, contexts));
            stack.push(this);
            return end - 1;
        }
        TupleArguments.Call call = TupleArguments.read(tokens, pos + 1);
        if (call.arguments().size() != 2) {
            return super.parse(tokens, pos, stack, contexts);
        }

        ExpressionParser parser = new ExpressionParser(configurationRegistry);
        TupleArguments.Argument input = call.arguments().get(0);
        TupleArguments.Argument fallback = call.arguments().get(1);
        leftOperand = parser.parseArgument(tokens, input.start(), input.end(), contexts);
        rightOperand.add(parser.parseArgument(tokens, fallback.start(), fallback.end(), contexts));
        stack.push(this);
        return call.end();
    }

    /** Stop at the enclosing argument or statement boundary, preserving nested calls. */
    private int fallbackEnd(String[] tokens, int start) {
        int depth = 0;
        for (int i = start; i < tokens.length; i++) {
            String token = tokens[i];
            if (depth == 0 && java.util.Set.of(")", "]", ",", ";", "THEN", "ELSE", "ENDIF",
                    "then", "else", "endif").contains(token)) {
                return i;
            }
            if ("(".equals(token) || "[".equals(token)) {
                depth++;
            } else if (")".equals(token) || "]".equals(token)) {
                depth--;
            }
        }
        return tokens.length;
    }

    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        LiteralExpression<?> input = leftOperand.interpret(instances);
        Object value = input.getValue();
        return value == null ? rightOperand.get(0).interpret(instances) : input;
    }

    @Override
    public String toString() {
        if (leftOperand == null || rightOperand.size() != 1) {
            return super.toString();
        }
        return "coalesce(" + leftOperand.toString().trim() + ", " + rightOperand.get(0).toString().trim() + ")";
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
