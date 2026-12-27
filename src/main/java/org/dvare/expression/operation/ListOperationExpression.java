package org.dvare.expression.operation;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.Expression;

import java.util.ArrayList;
import java.util.List;

/**
 * @author Muhammad Hammad
 * @since 2016-06-30
 */
public abstract class ListOperationExpression extends AggregationOperationExpression {

    public ListOperationExpression(OperationType operationType) {
        super(operationType);
    }

    protected List<?> includedFilter(Expression include, InstancesBinding instances, List<?> values)
            throws InterpretException {
        return excludedFilter(include, null, instances, values);
    }

    /** Apply both predicates to the current item without modifying the input list. */
    protected List<?> excludedFilter(Expression include, Expression exclude, InstancesBinding instances, List<?> values)
            throws InterpretException {
        ListItemExpression included = new ListItemExpression(include, instances);
        ListItemExpression excluded = exclude == null ? null : new ListItemExpression(exclude, instances);
        List<Object> result = new ArrayList<>();
        for (Object value : values) {
            if (included.matches(value) && (excluded == null || !excluded.matches(value))) {
                result.add(value);
            }
        }
        return result;
    }

    protected Boolean buildEqualityOperationExpression(Expression predicate, InstancesBinding instances, Object value)
            throws InterpretException {
        return new ListItemExpression(predicate, instances).matches(value);
    }

    protected boolean solveLogical(OperationExpression predicate, InstancesBinding instances, Object value)
            throws InterpretException {
        return buildEqualityOperationExpression(predicate, instances, value);
    }
}
