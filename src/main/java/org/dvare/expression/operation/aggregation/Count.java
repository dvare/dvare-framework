package org.dvare.expression.operation.aggregation;

import org.dvare.annotations.Operation;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.literal.IntegerLiteral;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.operation.NoArgumentAggregation;
import org.dvare.expression.operation.OperationType;

import java.util.List;
import java.util.Objects;

@Operation(type = OperationType.COUNT)
public class Count extends NoArgumentAggregation {
    public Count() {
        super(OperationType.COUNT);
    }

    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        List<?> values = extractValues(instances, leftOperand);
        return new IntegerLiteral(values == null ? 0 : (int) values.stream().filter(Objects::nonNull).count());
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
