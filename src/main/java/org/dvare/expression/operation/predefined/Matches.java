package org.dvare.expression.operation.predefined;

import org.dvare.annotations.Operation;
import org.dvare.expression.operation.OperationType;

@Operation(type = OperationType.MATCHES)
public class Matches extends TextOperation {
    public Matches() {
        super(OperationType.MATCHES, 1);
    }

    @Override
    public TextOperation copy() {
        return new Matches();
    }
}
