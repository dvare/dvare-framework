package org.dvare.expression.operation.predefined;

import org.dvare.annotations.Operation;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.datatype.StringType;
import org.dvare.expression.literal.ListLiteral;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.operation.OperationType;

import java.util.Arrays;
import java.util.regex.Pattern;

@Operation(type = OperationType.SPLIT)
public class Split extends ValueOperation {
    public Split() {
        super(OperationType.SPLIT, 1);
    }

    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        LiteralExpression<?> input = interpretOperand(leftOperand, instances);
        Object value = input.getValue();
        if (value == null) {
            return input;
        }
        String separator = text(rightOperand.get(0).interpret(instances).getValue());
        if (separator.isEmpty()) {
            throw new InterpretException("Split requires a nonempty separator");
        }
        String[] parts = text(value).split(Pattern.quote(separator), -1);
        return new ListLiteral(Arrays.asList(parts), StringType.class);
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
