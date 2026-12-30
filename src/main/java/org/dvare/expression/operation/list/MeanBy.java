package org.dvare.expression.operation.list;

import org.dvare.annotations.Operation;
import org.dvare.expression.operation.OperationType;

@Operation(type = OperationType.MEAN_BY)
public final class MeanBy extends FieldAggregate {
    public MeanBy() {
        super(OperationType.MEAN_BY);
    }
}
