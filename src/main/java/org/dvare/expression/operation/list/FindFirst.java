package org.dvare.expression.operation.list;

import org.dvare.annotations.Operation;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.operation.OperationType;

@Operation(type = OperationType.FIND_FIRST)
public class FindFirst extends FindOperation {
    public FindFirst() {
        super(OperationType.FIND_FIRST);
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
