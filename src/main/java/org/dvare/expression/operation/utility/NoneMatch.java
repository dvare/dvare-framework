package org.dvare.expression.operation.utility;

import org.dvare.annotations.Operation;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.operation.IterationOperationExpression;
import org.dvare.expression.operation.OperationType;

@Operation(type = OperationType.NONE_MATCH)
public class NoneMatch extends IterationOperationExpression {
    public NoneMatch() {
        super(OperationType.NONE_MATCH);
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
