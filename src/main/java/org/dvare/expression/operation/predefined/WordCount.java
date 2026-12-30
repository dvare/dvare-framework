package org.dvare.expression.operation.predefined;

import org.dvare.annotations.Operation;
import org.dvare.expression.operation.OperationType;

@Operation(type = OperationType.WORD_COUNT)
public class WordCount extends TextOperation {
    public WordCount() {
        super(OperationType.WORD_COUNT, 0);
    }

    @Override
    public TextOperation copy() {
        return new WordCount();
    }
}
