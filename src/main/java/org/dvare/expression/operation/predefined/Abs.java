package org.dvare.expression.operation.predefined;

import org.dvare.annotations.Operation;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.literal.DecimalLiteral;
import org.dvare.expression.literal.FloatLiteral;
import org.dvare.expression.literal.IntegerLiteral;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.operation.OperationType;

import java.math.BigDecimal;

@Operation(type = OperationType.ABS)
public class Abs extends ValueOperation {
    public Abs() {
        super(OperationType.ABS, 0);
    }

    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        LiteralExpression<?> input = interpretOperand(leftOperand, instances);
        Object value = input.getValue();
        if (value == null) {
            return input;
        }
        if (value instanceof Integer) {
            if (value.equals(Integer.MIN_VALUE)) {
                throw new InterpretException("Integer overflow in abs");
            }
            return new IntegerLiteral(Math.abs((Integer) value));
        }
        if (value instanceof Float) {
            return new FloatLiteral(Math.abs((Float) value));
        }
        if (value instanceof BigDecimal) {
            return new DecimalLiteral(((BigDecimal) value).abs());
        }
        throw new InterpretException("Abs requires a number");
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
