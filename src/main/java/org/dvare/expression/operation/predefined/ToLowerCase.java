package org.dvare.expression.operation.predefined;

import org.dvare.annotations.Operation;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.literal.StringLiteral;
import org.dvare.expression.operation.OperationType;

import java.util.Locale;

@Operation(type = OperationType.TO_LOWER_CASE)
public class ToLowerCase extends ValueOperation {
    public ToLowerCase() {
        super(OperationType.TO_LOWER_CASE, 0);
    }

    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        LiteralExpression<?> input = interpretOperand(leftOperand, instances);
        Object value = input.getValue();
        if (value == null) {
            return input;
        }
        return new StringLiteral(text(value).toLowerCase(Locale.ROOT));
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
