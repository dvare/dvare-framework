package org.dvare.expression.operation.list;

import org.dvare.annotations.Operation;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.datatype.PairType;
import org.dvare.expression.operation.OperationType;
import org.dvare.util.Pair;

import java.util.List;

/**
 * @author Muhammad Hammad
 * @since 2016-06-30
 */
@Operation(type = OperationType.PAIR_LIST)
public class PairOperation extends PositionalTupleListOperation {
    public PairOperation() {
        super(OperationType.PAIR_LIST, 2, PairType.class);
    }

    @Override
    protected Pair<?, ?> buildRow(List<Object> fields) {
        return Pair.of(fields.get(0), fields.get(1));
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
