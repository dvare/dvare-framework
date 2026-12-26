package org.dvare.expression.datatype;

import org.dvare.annotations.Type;
import org.dvare.expression.ExpressionVisitor;

@Type(dataType = DataType.TupleType)
public class TupleType extends DataTypeExpression {
    public TupleType() {
        super(DataType.TupleType);
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
