package org.dvare.expression.operation.predefined;

import org.dvare.annotations.Operation;
import org.dvare.expression.operation.OperationType;

@Operation(type = OperationType.CAPITALIZE)
public class Capitalize extends TextOperation {
    public Capitalize() {
        super(OperationType.CAPITALIZE, 0);
    }

    @Override
    public TextOperation copy() {
        return new Capitalize();
    }
}
