package org.dvare.expression.operation.aggregation;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.literal.FloatLiteral;
import org.dvare.expression.literal.IntegerLiteral;
import org.dvare.expression.literal.ListLiteral;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.literal.NullLiteral;
import org.dvare.expression.operation.AggregationOperationExpression;
import org.dvare.expression.operation.OperationType;
import org.dvare.expression.operation.list.ValuesOperation;

import java.util.ArrayList;
import java.util.List;

/** Collect numeric inputs once per evaluation, without modifying the source list. */
abstract class NumericAggregation extends AggregationOperationExpression {
    NumericAggregation(OperationType type) {
        super(type);
    }

    /** Empty or entirely null inputs have no statistic. */
    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        ValuesOperation operation = new ValuesOperation();
        operation.setLeftOperand(leftOperand);
        LiteralExpression<?> result = operation.interpret(instances);
        if (!(result instanceof ListLiteral)) {
            return new NullLiteral<>();
        }

        List<Number> numbers = new ArrayList<>();
        for (Object value : ((ListLiteral) result).getValue()) {
            if (value instanceof Integer || value instanceof Float) {
                numbers.add((Number) value);
            }
        }
        if (numbers.isEmpty()) {
            return new NullLiteral<>();
        }

        // Keep the existing integer result type, including truncation of fractions.
        double statistic = calculate(numbers);
        if (numbers.get(0) instanceof Integer) {
            return new IntegerLiteral((int) statistic);
        }
        return new FloatLiteral((float) statistic);
    }

    /** Compute a statistic over a nonempty, private copy of the numeric inputs. */
    abstract double calculate(List<Number> numbers);
}
