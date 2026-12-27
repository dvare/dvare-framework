package org.dvare.expression.operation.list;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.Expression;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.literal.NullLiteral;
import org.dvare.expression.operation.AggregationOperationExpression;
import org.dvare.expression.operation.ArithmeticOperationExpression;
import org.dvare.expression.operation.ChainOperationExpression;
import org.dvare.expression.operation.ListItemExpression;
import org.dvare.expression.operation.LogicalOperationExpression;
import org.dvare.expression.operation.OperationType;
import org.dvare.expression.operation.RelationalOperationExpression;
import org.dvare.expression.operation.utility.LeftPriority;

import java.util.List;

/** Look up an item by a predicate, a one-based index, or a value. */
abstract class LookupOperation extends AggregationOperationExpression {
    LookupOperation(OperationType type) {
        super(type);
    }

    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        List<?> values = extractValues(instances, leftOperand);
        if (values == null || rightOperand.isEmpty()) {
            return missing();
        }
        Expression argument = rightOperand.get(0);
        if (isPredicate(argument)) {
            ListItemExpression predicate = new ListItemExpression(argument, instances);
            for (int index = 0; index < values.size(); index++) {
                if (predicate.matches(values.get(index))) {
                    return result(values, index);
                }
            }
            return missing();
        }
        Object value = argument.interpret(instances).getValue();
        if (value == null) {
            return missing();
        }
        if (operationType == OperationType.GET_ITEM) {
            return value instanceof Integer index && index > 0 && index <= values.size()
                    ? result(values, index - 1) : missing();
        }
        return result(values, values.indexOf(value));
    }

    private boolean isPredicate(Expression argument) {
        if (argument instanceof ChainOperationExpression chain) {
            return chain.getLeftOperand() != null;
        }
        return argument instanceof LogicalOperationExpression || argument instanceof LeftPriority
                || argument instanceof RelationalOperationExpression && !(argument instanceof ArithmeticOperationExpression);
    }

    protected LiteralExpression<?> missing() {
        return new NullLiteral<>();
    }

    protected abstract LiteralExpression<?> result(List<?> values, int index) throws InterpretException;
}
