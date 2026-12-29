package org.dvare.expression.operation.aggregation;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.literal.NullLiteral;
import org.dvare.expression.literal.StringLiteral;
import org.dvare.expression.operation.NoArgumentAggregation;
import org.dvare.expression.operation.OperationType;

import java.util.List;

/** Select a string by code point count, keeping the first string of a tied length. */
abstract class StringLengthAggregation extends NoArgumentAggregation {
    StringLengthAggregation(OperationType type) {
        super(type);
    }

    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        List<?> values = extractValues(instances, leftOperand);
        if (values == null) {
            return new NullLiteral<>();
        }

        String selected = null;
        int selectedLength = 0;
        for (Object value : values) {
            if (value == null) {
                continue;
            }
            if (!(value instanceof String text)) {
                throw new InterpretException(getSymbols().get(0) + " requires string values");
            }
            int length = text.codePointCount(0, text.length());
            boolean better = operationType == OperationType.SHORTEST ? length < selectedLength : length > selectedLength;
            if (selected == null || better) {
                selected = text;
                selectedLength = length;
            }
        }
        return selected == null ? new NullLiteral<>() : new StringLiteral(selected);
    }
}
