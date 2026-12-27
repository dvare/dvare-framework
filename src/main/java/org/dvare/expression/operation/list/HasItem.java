package org.dvare.expression.operation.list;

import org.dvare.annotations.Operation;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.literal.BooleanLiteral;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.operation.OperationType;

import java.util.List;

/**
 * @author Muhammad Hammad
 * @since 2016-06-30
 */
@Operation(type = OperationType.HAS_ITEM)
public class HasItem extends LookupOperation {
    public HasItem() {
        super(OperationType.HAS_ITEM);
    }

    @Override
    protected LiteralExpression<?> result(List<?> values, int index) throws InterpretException {
        return new BooleanLiteral(index >= 0);
    }

    @Override
    protected LiteralExpression<?> missing() {
        return new BooleanLiteral(false);
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> v) {
        return v.visit(this);
    }

}
