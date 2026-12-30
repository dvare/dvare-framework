package org.dvare.expression.operation.list;

import org.dvare.annotations.Operation;
import org.dvare.expression.operation.OperationType;

@Operation(type = OperationType.SUM_BY)
public final class SumBy extends FieldAggregate {
    public SumBy() {
        super(OperationType.SUM_BY);
    }
}
