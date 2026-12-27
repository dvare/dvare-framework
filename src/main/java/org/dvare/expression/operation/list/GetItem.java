package org.dvare.expression.operation.list;

import org.dvare.annotations.Operation;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.literal.LiteralType;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.operation.OperationType;

import java.util.List;

/**
 * @author Muhammad Hammad
 * @since 2016-06-30
 */
@Operation(type = OperationType.GET_ITEM)
public class GetItem extends LookupOperation {
    public GetItem() {
        super(OperationType.GET_ITEM);
    }

    @Override
    protected LiteralExpression<?> result(List<?> values, int index) throws InterpretException {
        return LiteralType.getLiteralExpression(values.get(index), dataTypeExpression);
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> v) {
        return v.visit(this);
    }

}
