package org.dvare.expression.operation.predefined;

import org.dvare.annotations.Operation;
import org.dvare.expression.operation.OperationType;

@Operation(type = OperationType.REPEAT)
public class Repeat extends TextOperation {
    public Repeat() {
        super(OperationType.REPEAT, 1);
    }

    @Override
    public TextOperation copy() {
        return new Repeat();
    }
}
