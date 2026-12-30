package org.dvare.expression.operation.list;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.literal.LiteralType;
import org.dvare.expression.literal.NullLiteral;
import org.dvare.expression.operation.ListItemExpression;
import org.dvare.expression.operation.OperationType;

import java.util.List;

abstract class FindOperation extends RowOperation {
    FindOperation(OperationType type) {
        super(type);
    }

    /** Search from the requested end and stop at the first matching item. */
    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        List<?> values = extractValues(instances, leftOperand);
        if (values != null) {
            Evaluation predicate = evaluator(instances);
            boolean forward = operationType == OperationType.FIND_FIRST;
            for (int i = 0; i < values.size(); i++) {
                Object item = values.get(forward ? i : values.size() - 1 - i);
                if (ListItemExpression.isMatch(predicate.evaluate(item))) {
                    return LiteralType.getLiteralExpression(item, dataTypeExpression);
                }
            }
        }
        return new NullLiteral<>();
    }
}
