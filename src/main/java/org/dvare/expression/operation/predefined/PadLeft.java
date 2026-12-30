package org.dvare.expression.operation.predefined;

import org.dvare.annotations.Operation;
import org.dvare.expression.operation.OperationType;

@Operation(type = OperationType.PAD_LEFT)
public class PadLeft extends TextOperation {
    public PadLeft() {
        super(OperationType.PAD_LEFT, 2);
    }

    @Override
    public TextOperation copy() {
        return new PadLeft();
    }
}
