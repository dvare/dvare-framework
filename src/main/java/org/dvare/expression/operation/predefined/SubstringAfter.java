package org.dvare.expression.operation.predefined;

import org.dvare.annotations.Operation;
import org.dvare.expression.operation.OperationType;

@Operation(type = OperationType.SUBSTRING_AFTER)
public class SubstringAfter extends TextOperation {
    public SubstringAfter() {
        super(OperationType.SUBSTRING_AFTER, 1);
    }

    @Override
    public TextOperation copy() {
        return new SubstringAfter();
    }
}
