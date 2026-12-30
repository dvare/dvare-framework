package org.dvare.expression.operation.aggregation;

import org.dvare.annotations.Operation;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.datatype.DataType;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.literal.LiteralType;
import org.dvare.expression.literal.ListLiteral;
import org.dvare.expression.literal.NullLiteral;
import org.dvare.expression.operation.NoArgumentAggregation;
import org.dvare.expression.operation.OperationType;
import org.dvare.expression.operation.list.ValuesOperation;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

@Operation(type = OperationType.MODE, dataTypes = {
        DataType.IntegerType, DataType.FloatType, DataType.DecimalType, DataType.StringType})
public class Mode extends NoArgumentAggregation {
    public Mode() {
        super(OperationType.MODE);
    }

    /** Return the most frequent value, using the first appearance to break ties. */
    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        ValuesOperation projection = new ValuesOperation();
        projection.setLeftOperand(leftOperand);
        if (!(projection.interpret(instances) instanceof ListLiteral list)) {
            return new NullLiteral<>();
        }

        Map<Object, Integer> counts = new LinkedHashMap<>();
        Map<Object, Object> originals = new LinkedHashMap<>();
        for (Object value : list.getValue()) {
            if (value == null) {
                continue;
            }
            if (!(value instanceof Integer || value instanceof Float
                    || value instanceof BigDecimal || value instanceof String)) {
                throw new InterpretException("mode requires numeric or string values");
            }
            Object key = value instanceof BigDecimal decimal ? decimal.stripTrailingZeros() : value;
            counts.merge(key, 1, Integer::sum);
            originals.putIfAbsent(key, value);
        }

        Object winner = null;
        int frequency = 0;
        for (Map.Entry<Object, Integer> entry : counts.entrySet()) {
            if (entry.getValue() > frequency) {
                winner = originals.get(entry.getKey());
                frequency = entry.getValue();
            }
        }
        return winner == null ? new NullLiteral<>() : LiteralType.getLiteralExpression(winner, list.getType());
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
