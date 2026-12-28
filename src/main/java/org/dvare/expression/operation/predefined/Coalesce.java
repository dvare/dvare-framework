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
