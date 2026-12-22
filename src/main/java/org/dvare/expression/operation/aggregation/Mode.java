package org.dvare.expression.operation.aggregation;

import org.dvare.annotations.Operation;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.datatype.DataType;
import org.dvare.expression.operation.OperationType;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;

/**
 * @author Muhammad Hammad
 * @since 2016-06-30
 */
@Operation(type = OperationType.MODE, dataTypes = {DataType.FloatType, DataType.IntegerType})
public class Mode extends NumericAggregation {
    public Mode() {
        super(OperationType.MODE);
    }

    @Override
    double calculate(List<Number> numbers) {
        // Preserve first appearance when several values have the same frequency.
        Map<Number, Integer> counts = new LinkedHashMap<>();
        for (Number number : numbers) {
            counts.merge(number, 1, Integer::sum);
        }
        return Collections.max(counts.entrySet(), Map.Entry.comparingByValue()).getKey().doubleValue();
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> v) {
        return v.visit(this);
    }
}
