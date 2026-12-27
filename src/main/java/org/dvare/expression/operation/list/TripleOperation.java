package org.dvare.expression.operation.list;

import org.dvare.annotations.Operation;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.datatype.TripleType;
import org.dvare.expression.operation.OperationType;
import org.dvare.util.Triple;

import java.util.List;

/**
 * @author Muhammad Hammad
 * @since 2016-06-30
 */
@Operation(type = OperationType.TRIPLE_LIST)
public class TripleOperation extends PositionalTupleListOperation {
    public TripleOperation() {
        super(OperationType.TRIPLE_LIST, 3, TripleType.class);
    }

    @Override
    protected Triple<?, ?, ?> buildRow(List<Object> fields) {
        return Triple.of(fields.get(0), fields.get(1), fields.get(2));
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
