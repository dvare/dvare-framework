package org.dvare.expression.datatype;

import org.dvare.annotations.Type;
import org.dvare.expression.ExpressionVisitor;

@Type(dataType = DataType.TupleListType)
public class TupleListType extends DataTypeExpression {
    public TupleListType() {
        super(DataType.TupleListType);
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
