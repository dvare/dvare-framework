package org.dvare.expression.operation.predefined;

import org.dvare.annotations.Operation;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.literal.StringLiteral;
import org.dvare.expression.operation.OperationType;

@Operation(type = OperationType.REPLACE)
public class Replace extends ValueOperation {
    public Replace() {
        super(OperationType.REPLACE, 2);
    }

    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        LiteralExpression<?> input = interpretOperand(leftOperand, instances);
        Object value = input.getValue();
        if (value == null) {
            return input;
        }
        String target = text(rightOperand.get(0).interpret(instances).getValue());
        String replacement = text(rightOperand.get(1).interpret(instances).getValue());
        return new StringLiteral(text(value).replace(target, replacement));
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
