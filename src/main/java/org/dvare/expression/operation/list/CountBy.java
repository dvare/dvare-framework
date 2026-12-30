package org.dvare.expression.operation.list;

import org.dvare.annotations.Operation;
import org.dvare.expression.operation.OperationType;

@Operation(type = OperationType.COUNT_BY)
public final class CountBy extends FieldAggregate {
    public CountBy() {
        super(OperationType.COUNT_BY);
    }
}
