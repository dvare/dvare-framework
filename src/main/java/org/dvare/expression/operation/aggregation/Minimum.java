package org.dvare.expression.operation.aggregation;

import org.dvare.annotations.Operation;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.datatype.DataType;
import org.dvare.expression.operation.OperationType;

import java.math.BigDecimal;
import java.util.List;

/**
 * @author Muhammad Hammad
 * @since 2016-06-30
 */
@Operation(type = OperationType.MINIMUM, dataTypes = {DataType.FloatType, DataType.IntegerType, DataType.DecimalType})
public class Minimum extends NumericAggregation {
    public Minimum() {
        super(OperationType.MINIMUM);
    }

    @Override
    double calculate(List<Number> numbers) {
        return numbers.stream().mapToDouble(Number::doubleValue).min().getAsDouble();
    }

    @Override
    BigDecimal calculateDecimal(List<BigDecimal> numbers) {
        return numbers.stream().min(BigDecimal::compareTo).orElseThrow();
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> v) {
        return v.visit(this);
    }
}
