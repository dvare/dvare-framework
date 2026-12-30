package org.dvare.expression.operation.list;

import org.dvare.annotations.Operation;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.operation.OperationType;

@Operation(type = OperationType.FIND_LAST)
public class FindLast extends FindOperation {
    public FindLast() {
        super(OperationType.FIND_LAST);
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
