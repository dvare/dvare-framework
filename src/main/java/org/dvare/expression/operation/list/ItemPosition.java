package org.dvare.expression.operation.list;

import org.dvare.annotations.Operation;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.literal.IntegerLiteral;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.operation.OperationType;

import java.util.List;

/**
 * @author Muhammad Hammad
 * @since 2016-06-30
 */
@Operation(type = OperationType.ITEM_POSITION)
public class ItemPosition extends LookupOperation {
    public ItemPosition() {
        super(OperationType.ITEM_POSITION);
    }

    @Override
    protected LiteralExpression<?> result(List<?> values, int index) throws InterpretException {
        return new IntegerLiteral(index + 1);
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> v) {
        return v.visit(this);
    }

}
