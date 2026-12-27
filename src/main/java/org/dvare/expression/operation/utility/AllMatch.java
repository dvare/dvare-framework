package org.dvare.expression.operation.utility;

import org.dvare.annotations.Operation;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.operation.IterationOperationExpression;
import org.dvare.expression.operation.OperationType;

@Operation(type = OperationType.ALL_MATCH)
public class AllMatch extends IterationOperationExpression {
    public AllMatch() {
        super(OperationType.ALL_MATCH);
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
