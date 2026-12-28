package org.dvare.expression.operation.list;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.dvare.expression.datatype.DataType;
import org.dvare.expression.literal.IntegerLiteral;
import org.dvare.expression.literal.ListLiteral;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.literal.NullLiteral;
import org.dvare.expression.operation.ListOperationExpression;
import org.dvare.expression.operation.OperationType;
import org.dvare.parser.ExpressionParser;

import java.util.ArrayList;
import java.util.List;
import java.util.Stack;

/** Keep or drop a prefix while preserving the list's element type and order. */
abstract class ListSliceOperation extends ListOperationExpression {
    ListSliceOperation(OperationType type) {
        super(type);
    }

    /** Parse a single count expression, such as take(2) or skip(order.offset). */
    @Override
    public Integer findNextExpression(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts)
            throws ExpressionParseException {
        TupleArguments.Call call = TupleArguments.read(tokens, pos);
        if (call.arguments().size() != 1) {
            throw new ExpressionParseException(getSymbols().get(0) + " expects one count").atToken(call.end());
        }
        TupleArguments.Argument argument = call.arguments().get(0);
        Expression count = new ExpressionParser(configurationRegistry)
                .parseArgument(tokens, argument.start(), argument.end(), contexts);
        DataType type = TupleSchema.inferredType(count, contexts);
        if ((type != null && type != DataType.IntegerType)
                || (count instanceof IntegerLiteral literal && literal.getValue() < 0)) {
            throw new ExpressionParseException(getSymbols().get(0) + " requires a non-negative integer")
                    .atToken(argument.start());
        }
        rightOperand.add(count);
        return call.end();
    }

    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        Object count = rightOperand.get(0).interpret(instances).getValue();
        if (!(count instanceof Integer size) || size < 0) {
            throw new InterpretException(getSymbols().get(0) + " requires a non-negative integer");
        }
        List<?> values = extractValues(instances, leftOperand);
        if (values == null) {
            return new NullLiteral<>();
        }
        int boundary = Math.min(size, values.size());
        List<?> slice = operationType == OperationType.TAKE
                ? values.subList(0, boundary) : values.subList(boundary, values.size());
        return new ListLiteral(new ArrayList<>(slice), dataTypeExpression);
    }
}
