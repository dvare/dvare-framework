package org.dvare.expression.veriable;


import java.math.BigDecimal;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.datatype.DecimalType;

public class DecimalVariable extends VariableExpression<BigDecimal> {


    public DecimalVariable(String name) {
        this(name, null);
    }


    public DecimalVariable(String name, BigDecimal value) {
        super(name, DecimalType.class, value);
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> v) {
        return v.visit(this);
    }
}