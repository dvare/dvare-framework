package org.dvare.expression.operation.list;

import org.dvare.annotations.Operation;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.operation.OperationType;

@Operation(type = OperationType.SKIP)
public class SkipOperation extends ListSliceOperation {
    public SkipOperation() {
        super(OperationType.SKIP);
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
