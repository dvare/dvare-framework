package org.dvare.expression.literal;


import java.math.BigDecimal;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.datatype.DecimalType;

public class DecimalLiteral extends LiteralExpression<BigDecimal> {


    public DecimalLiteral(BigDecimal value) {
        super(value, DecimalType.class);
    }

    @Override
    public String toString() {
        return "'" + value.toPlainString() + "' -> toDecimal()";
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> v) {
        return v.visit(this);
    }
}
