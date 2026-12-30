package org.dvare.expression.operation.list;

import org.dvare.annotations.Operation;
import org.dvare.expression.operation.OperationType;

@Operation(type = OperationType.MAX_BY)
public final class MaxBy extends FieldAggregate {
    public MaxBy() {
        super(OperationType.MAX_BY);
    }
}
