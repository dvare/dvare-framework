package org.dvare.expression.literal;


import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.datatype.DateType;

import java.time.LocalDate;

public class DateLiteral extends LiteralExpression<LocalDate> {

    public DateLiteral(LocalDate value) {
        super(value, DateType.class);
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> v) {
        return v.visit(this);
    }

    /** Use explicit date syntax for years such as 0026 that look like subtraction. */
    @Override
    public String toString() {
        if (value == null) {
            return "null";
        }
        String formatted = value.format(LiteralType.dateFormat);
        if (value.getYear() < 1000) {
            return "date(" + formatted + ", dd-MM-yyyy)";
        }
        return value.toString();
    }
}
