package org.dvare.expression.operation.aggregation;

import org.dvare.annotations.Operation;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.datatype.DataType;
import org.dvare.expression.datatype.FloatType;
import org.dvare.expression.datatype.StringType;
import org.dvare.expression.literal.FloatLiteral;
import org.dvare.expression.literal.IntegerLiteral;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.literal.NullLiteral;
import org.dvare.expression.literal.StringLiteral;
import org.dvare.expression.operation.AggregationOperationExpression;
import org.dvare.expression.operation.OperationType;

import java.util.List;

/**
 * @author Muhammad Hammad
 * @since 2016-06-30
 */
@Operation(type = OperationType.SUM, dataTypes = {DataType.FloatType, DataType.IntegerType})
public class Sum extends AggregationOperationExpression {
    public Sum() {
        super(OperationType.SUM);
    }

    /** Start each evaluation at zero, including for list literals such as [1,2] -> sum(). */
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
        int integers = 0;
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
        return new IntegerLiteral(integers);
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> v) {
        return v.visit(this);
    }

}