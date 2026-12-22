package org.dvare.expression.operation.aggregation;

import org.dvare.annotations.Operation;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.datatype.DataType;
import org.dvare.expression.operation.OperationType;

import java.util.Comparator;
import java.util.List;

/**
 * @author Muhammad Hammad
 * @since 2016-06-30
 */
@Operation(type = OperationType.MEDIAN, dataTypes = {DataType.FloatType, DataType.IntegerType})
public class Median extends NumericAggregation {
    public Median() {
        super(OperationType.MEDIAN);
    }

    @Override
    double calculate(List<Number> numbers) {
        numbers.sort(Comparator.comparingDouble(Number::doubleValue));
        int middle = numbers.size() / 2;
        double upper = numbers.get(middle).doubleValue();
        if (numbers.size() % 2 == 1) {
            return upper;
        }
        return (numbers.get(middle - 1).doubleValue() + upper) / 2;
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> v) {
        return v.visit(this);
    }
}
