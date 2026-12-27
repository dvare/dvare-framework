package org.dvare.expression.operation.utility;

import org.dvare.annotations.Operation;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.literal.ListLiteral;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.literal.NullLiteral;
import org.dvare.expression.operation.IterationOperationExpression;
import org.dvare.expression.operation.OperationType;

import java.util.ArrayList;
import java.util.List;

/**
 * @author Muhammad Hammad
 * @since 2016-06-30
 */
@Operation(type = OperationType.FOREACH)
public class ForEach extends IterationOperationExpression {


    public ForEach() {
        super(OperationType.FOREACH);
    }


    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        List<?> values = items(instances);
        if (values == null) {
            return new NullLiteral<>();
        }
        List<Object> results = new ArrayList<>(values.size());
        dataTypeExpression = null;
        for (Object value : values) {
            LiteralExpression<?> result = evaluateItem(instances, value);
            if (result.getValue() != null) {
                dataTypeExpression = result.getType();
                results.add(result.getValue());
            }
        }
        return new ListLiteral(results, dataTypeExpression);
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> v) {
        return v.visit(this);
    }
}
