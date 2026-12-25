package org.dvare.expression.operation.predefined;

import org.dvare.annotations.Operation;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.literal.DecimalLiteral;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.operation.OperationType;

import java.math.BigDecimal;

@Operation(type = OperationType.TO_DECIMAL)
public class ToDecimal extends ValueOperation {
    public ToDecimal() {
        super(OperationType.TO_DECIMAL, 0);
    }

    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        LiteralExpression<?> input = interpretOperand(leftOperand, instances);
        Object value = input.getValue();
        if (value == null) {
            return input;
        }
        try {
            return new DecimalLiteral(new BigDecimal(value.toString()));
        } catch (NumberFormatException error) {
            throw new InterpretException("Invalid decimal " + value, error);
        }
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
