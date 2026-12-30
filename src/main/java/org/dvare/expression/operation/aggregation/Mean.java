package org.dvare.expression.operation.aggregation;

import org.dvare.annotations.Operation;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.datatype.DataType;
import org.dvare.expression.operation.OperationType;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.List;

/**
 * @author Muhammad Hammad
 * @since 2016-06-30
 */
@Operation(type = OperationType.MEAN, dataTypes = {DataType.FloatType, DataType.IntegerType, DataType.DecimalType})
public class Mean extends NumericAggregation {
    public Mean() {
        super(OperationType.MEAN);
    }

    @Override
    double calculate(List<Number> numbers) {
        return numbers.stream().mapToDouble(Number::doubleValue).average().getAsDouble();
    }

    @Override
    BigDecimal calculateDecimal(List<BigDecimal> numbers) {
        return numbers.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(numbers.size()), MathContext.DECIMAL128);
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> v) {
        return v.visit(this);
    }
}
