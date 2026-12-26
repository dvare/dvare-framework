package org.dvare.expression.literal;

import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.datatype.TupleType;
import org.dvare.util.Tuple;

public class TupleLiteral extends LiteralExpression<Tuple> {
    public TupleLiteral(Tuple value) {
        super(value, TupleType.class);
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
