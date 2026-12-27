package org.dvare.expression.operation.list;

import org.dvare.annotations.Operation;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.literal.ListLiteral;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.literal.NullLiteral;
import org.dvare.expression.operation.ListItemExpression;
import org.dvare.expression.operation.OperationType;

import java.util.ArrayList;
import java.util.List;

/**
 * @author Muhammad Hammad
 * @since 2016-06-30
 */
@Operation(type = OperationType.FILTER)
public class FilterOperation extends RowOperation {
    public FilterOperation() {
        super(OperationType.FILTER);
    }

    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        List<?> values = extractValues(instances, leftOperand);
        if (values == null) {
            return new NullLiteral<>();
        }
        Evaluation predicate = evaluator(instances);
        List<Object> matches = new ArrayList<>();
        for (Object value : values) {
            if (ListItemExpression.isMatch(predicate.evaluate(value))) {
                matches.add(value);
            }
        }
        return new ListLiteral(matches, dataTypeExpression);
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
