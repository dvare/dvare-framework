package org.dvare.expression.literal;


import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.datatype.DateTimeType;

import java.time.LocalDateTime;

public class DateTimeLiteral extends LiteralExpression<LocalDateTime> {


    public DateTimeLiteral(LocalDateTime value) {
        super(value, DateTimeType.class);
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
        String formatted = value.format(LiteralType.dateTimeFormat);
        if (value.getYear() < 1000) {
            return "dateTime(" + formatted + ", dd-MM-yyyy-HH:mm:ss)";
        }
        return formatted;
    }
}
