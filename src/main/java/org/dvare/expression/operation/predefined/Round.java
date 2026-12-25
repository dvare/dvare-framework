package org.dvare.expression.operation.predefined;

import org.dvare.annotations.Operation;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.literal.DecimalLiteral;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.operation.OperationType;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Operation(type = OperationType.ROUND)
public class Round extends ValueOperation {
    public Round() {
        super(OperationType.ROUND, 1);
    }

    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        LiteralExpression<?> input = interpretOperand(leftOperand, instances);
        Object value = input.getValue();
        if (value == null) {
            return input;
        }
        Object scale = rightOperand.get(0).interpret(instances).getValue();
        if (!(value instanceof Number) || !(scale instanceof Integer)) {
            throw new InterpretException("Round requires a number and an integer scale");
        }
        BigDecimal number = new BigDecimal(value.toString());
        return new DecimalLiteral(number.setScale((Integer) scale, RoundingMode.HALF_UP));
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
