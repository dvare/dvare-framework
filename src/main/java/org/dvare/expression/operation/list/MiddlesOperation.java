package org.dvare.expression.operation.list;

import org.dvare.annotations.Operation;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.operation.OperationType;

/**
 * @author Muhammad Hammad
 * @since 2016-06-30
 */
@Operation(type = OperationType.MIDDLES)
public class MiddlesOperation extends ColumnOperation {
    public MiddlesOperation() {
        super(OperationType.MIDDLES, TupleFieldPosition.MIDDLE);
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> v) {
        return v.visit(this);
    }

}
