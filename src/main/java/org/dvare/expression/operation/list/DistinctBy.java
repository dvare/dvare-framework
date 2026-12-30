package org.dvare.expression.operation.list;

import org.dvare.annotations.Operation;
import org.dvare.expression.operation.OperationType;

@Operation(type = OperationType.DISTINCT_BY)
public final class DistinctBy extends FieldAggregate {
    public DistinctBy() {
        super(OperationType.DISTINCT_BY);
    }
}
