package org.dvare.expression.veriable;

import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.datatype.TupleType;
import org.dvare.util.Tuple;

public class TupleVariable extends VariableExpression<Tuple> {
    public TupleVariable(String name) {
        super(name, TupleType.class, null);
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
