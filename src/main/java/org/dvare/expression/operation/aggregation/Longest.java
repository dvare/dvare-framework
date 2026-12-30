package org.dvare.expression.operation.aggregation;

import org.dvare.annotations.Operation;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.datatype.DataType;
import org.dvare.expression.operation.OperationType;

@Operation(type = OperationType.LONGEST, dataTypes = {DataType.StringType})
public class Longest extends StringLengthAggregation {
    public Longest() {
        super(OperationType.LONGEST);
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
