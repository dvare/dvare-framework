package org.dvare.expression.operation.predefined;

import org.dvare.annotations.Operation;
import org.dvare.expression.operation.OperationType;

@Operation(type = OperationType.TITLE_CASE)
public class TitleCase extends TextOperation {
    public TitleCase() {
        super(OperationType.TITLE_CASE, 0);
    }

    @Override
    public TextOperation copy() {
        return new TitleCase();
    }
}
