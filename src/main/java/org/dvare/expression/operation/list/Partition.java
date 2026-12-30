package org.dvare.expression.operation.list;

import org.dvare.annotations.Operation;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.operation.OperationType;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.literal.ListLiteral;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.literal.NullLiteral;
import org.dvare.expression.operation.ListItemExpression;

import java.util.ArrayList;
import java.util.List;

@Operation(type = OperationType.PARTITION)
public class Partition extends RowOperation {
    public Partition() {
        super(OperationType.PARTITION);
    }

    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        List<?> values = extractValues(instances, leftOperand);
        if (values == null) {
            return new NullLiteral<>();
        }
        List<Object> matches = new ArrayList<>();
        List<Object> others = new ArrayList<>();
        Evaluation predicate = evaluator(instances);
        for (Object value : values) {
            boolean included = ListItemExpression.isMatch(predicate.evaluate(value));
            (included ? matches : others).add(value);
        }
        return new ListLiteral(List.of(matches, others), dataTypeExpression);
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
