package org.dvare.expression.operation.predefined;

import org.dvare.annotations.Operation;
import org.dvare.expression.operation.OperationType;

@Operation(type = OperationType.SUBSTRING_BEFORE)
public class SubstringBefore extends TextOperation {
    public SubstringBefore() {
        super(OperationType.SUBSTRING_BEFORE, 1);
    }

    @Override
    public TextOperation copy() {
        return new SubstringBefore();
    }
}
