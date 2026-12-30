package org.dvare.expression.operation.aggregation;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.literal.DecimalLiteral;
import org.dvare.expression.literal.FloatLiteral;
import org.dvare.expression.literal.IntegerLiteral;
import org.dvare.expression.literal.ListLiteral;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.literal.NullLiteral;
import org.dvare.expression.operation.NoArgumentAggregation;
import org.dvare.expression.operation.OperationType;
import org.dvare.expression.operation.list.ValuesOperation;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Collect numeric inputs once per evaluation, without modifying the source list. */
abstract class NumericAggregation extends NoArgumentAggregation {
    NumericAggregation(OperationType type) {
        super(type);
    }

    /** Empty or entirely null inputs have no statistic. */
    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        List<?> values = inputValues(instances);
        if (values.isEmpty()) {
            return new NullLiteral<>();
        }
        if (values.stream().anyMatch(BigDecimal.class::isInstance)) {
            List<BigDecimal> decimals = new ArrayList<>();
            for (Object value : values) {
                if (!(value instanceof BigDecimal)) {
                    throw new InterpretException(getSymbols().get(0) + " requires consistent decimal inputs");
                }
                decimals.add((BigDecimal) value);
            }
            return new DecimalLiteral(calculateDecimal(decimals));
        }

        List<Number> numbers = new ArrayList<>();
        for (Object value : values) {
            if (!(value instanceof Integer || value instanceof Float)) {
                throw new InterpretException(getSymbols().get(0) + " requires numeric values");
            }
            numbers.add((Number) value);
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

    abstract BigDecimal calculateDecimal(List<BigDecimal> numbers);

    /** Project legacy row inputs onto their value column and discard null values. */
    private List<?> inputValues(InstancesBinding instances) throws InterpretException {
        ValuesOperation operation = new ValuesOperation();
        operation.setLeftOperand(leftOperand);
        LiteralExpression<?> result = operation.interpret(instances);
        return result instanceof ListLiteral list
                ? list.getValue().stream().filter(java.util.Objects::nonNull).toList() : List.of();
    }
}
