package org.dvare.expression.operation.aggregation;

import org.dvare.annotations.Operation;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.datatype.DataType;
import org.dvare.expression.datatype.DecimalType;
import org.dvare.expression.datatype.FloatType;
import org.dvare.expression.literal.DecimalLiteral;
import org.dvare.expression.datatype.StringType;
import org.dvare.expression.literal.FloatLiteral;
import org.dvare.expression.literal.IntegerLiteral;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.literal.NullLiteral;
import org.dvare.expression.literal.StringLiteral;
import org.dvare.expression.operation.NoArgumentAggregation;
import org.dvare.expression.operation.OperationType;

import java.math.BigDecimal;
import java.util.List;

/**
 * @author Muhammad Hammad
 * @since 2016-06-30
 */
@Operation(type = OperationType.SUM, dataTypes = {DataType.FloatType, DataType.IntegerType, DataType.DecimalType, DataType.StringType})
public class Sum extends NoArgumentAggregation {
    public Sum() {
        super(OperationType.SUM);
    }

    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        List<?> values = extractValues(instances, leftOperand);
        if (values == null) {
            return new NullLiteral<>();
        }
        if (dataTypeExpression == StringType.class) {
            StringBuilder text = new StringBuilder();
            for (Object value : values) {
                if (value != null) {
                    text.append(value);
                }
            }
            return new StringLiteral(text.toString());
        }
        if (dataTypeExpression == DecimalType.class || values.stream().anyMatch(BigDecimal.class::isInstance)) {
            BigDecimal total = BigDecimal.ZERO;
            for (Object value : values) {
                if (value instanceof BigDecimal decimal) {
                    total = total.add(decimal);
                } else if (value != null) {
                    throw new InterpretException("sum requires consistent decimal inputs");
                }
            }
            return new DecimalLiteral(total);
        }
        long integers = 0;
        float decimals = 0;
        boolean floating = dataTypeExpression == FloatType.class;
        for (Object value : values) {
            if (value instanceof Integer) {
                integers += (Integer) value;
            } else if (value instanceof Float) {
                floating = true;
                decimals += (Float) value;
            } else if (value != null) {
                throw new InterpretException("Sum requires numeric or string values");
            }
        }
        if (floating) {
            return new FloatLiteral(decimals + integers);
        }
        if (integers < Integer.MIN_VALUE || integers > Integer.MAX_VALUE) {
            throw new InterpretException("sum exceeds the integer range");
        }
        return new IntegerLiteral((int) integers);
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> v) {
        return v.visit(this);
    }

}