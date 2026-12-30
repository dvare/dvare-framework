package org.dvare.expression.operation.list;

import org.dvare.annotations.Operation;
import org.dvare.expression.operation.OperationType;

@Operation(type = OperationType.MIN_BY)
public final class MinBy extends FieldAggregate {
    public MinBy() {
        super(OperationType.MIN_BY);
    }
}
