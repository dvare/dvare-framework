package org.dvare.expression.operation.list;

import org.dvare.annotations.Operation;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.operation.OperationType;

@Operation(type = OperationType.TAKE)
public class TakeOperation extends ListSliceOperation {
    public TakeOperation() {
        super(OperationType.TAKE);
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
