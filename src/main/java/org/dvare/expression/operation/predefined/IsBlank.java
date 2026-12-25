package org.dvare.expression.operation.predefined;

import org.dvare.annotations.Operation;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.literal.BooleanLiteral;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.operation.OperationType;

@Operation(type = OperationType.IS_BLANK)
public class IsBlank extends ValueOperation {
    public IsBlank() {
        super(OperationType.IS_BLANK, 0);
    }

    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        LiteralExpression<?> input = interpretOperand(leftOperand, instances);
        Object value = input.getValue();
        return new BooleanLiteral(value == null || text(value).isBlank());
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
