package org.dvare.expression.operation.list;

import org.dvare.annotations.Operation;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.datatype.DataType;
import org.dvare.expression.datatype.IntegerType;
import org.dvare.expression.literal.ListLiteral;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.operation.ListOperationExpression;
import org.dvare.expression.operation.OperationType;

import java.util.ArrayList;
import java.util.List;
import java.util.Stack;

/** Inclusive integer sequences such as 1..5 and 3..-1. */
@Operation(type = OperationType.RANGE)
public final class IntegerRange extends ListOperationExpression {
    private static final int MAX_ITEMS = 1_000_000;

    public IntegerRange() {
        super(OperationType.RANGE);
    }

    @Override
    public Integer parse(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts)
            throws ExpressionParseException {
        if (pos == 0 || pos + 1 >= tokens.length) {
            throw new ExpressionParseException("Expected two integer bounds").atToken(pos);
        }
        leftOperand = stack.empty() ? buildExpression(tokens[pos - 1], contexts, pos - 1, tokens) : stack.pop();
        Expression end = buildExpression(tokens[pos + 1], contexts, pos + 1, tokens);
        if (TupleSchema.inferredType(leftOperand, contexts) != DataType.IntegerType) {
            throw new ExpressionParseException("Expected an integer start").atToken(pos - 1);
        }
        if (TupleSchema.inferredType(end, contexts) != DataType.IntegerType) {
            throw new ExpressionParseException("Expected an integer end").atToken(pos + 1);
        }
        rightOperand.add(end);
        stack.push(this);
        return pos + 1;
    }

    /** Calculate the length in long arithmetic before allocating or stepping near integer limits. */
    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        if (!(leftOperand.interpret(instances).getValue() instanceof Integer start)
                || !(rightOperand.get(0).interpret(instances).getValue() instanceof Integer end)) {
            throw new InterpretException("Range bounds cannot be null");
        }
        long size = Math.abs((long) end - start) + 1;
        if (size > MAX_ITEMS) {
            throw new InterpretException("Range exceeds " + MAX_ITEMS + " items");
        }
        List<Integer> result = new ArrayList<>((int) size);
        int step = start <= end ? 1 : -1;
        for (int i = 0; i < size; i++) {
            result.add(start + i * step);
        }
        return new ListLiteral(result, IntegerType.class);
    }

    @Override
    public String toString() {
        return leftOperand + ".." + rightOperand.get(0);
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
