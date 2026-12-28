package org.dvare.expression.operation.utility;

import org.dvare.annotations.Operation;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.operation.IterationOperationExpression;
import org.dvare.expression.operation.OperationType;

@Operation(type = OperationType.ANY_MATCH)
public class AnyMatch extends IterationOperationExpression {
    public AnyMatch() {
        super(OperationType.ANY_MATCH);
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
