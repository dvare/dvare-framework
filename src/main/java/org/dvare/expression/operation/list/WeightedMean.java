package org.dvare.expression.operation.list;

import org.dvare.annotations.Operation;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.datatype.DataType;
import org.dvare.expression.literal.DecimalLiteral;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.literal.NullLiteral;
import org.dvare.expression.operation.ListOperationExpression;
import org.dvare.expression.operation.OperationType;
import org.dvare.util.Tuple;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.List;
import java.util.Map;
import java.util.Stack;

@Operation(type = OperationType.WEIGHTED_MEAN)
public class WeightedMean extends ListOperationExpression {
    private String valueField;
    private String weightField;

    public WeightedMean() {
        super(OperationType.WEIGHTED_MEAN);
    }

    /** Read two numeric tuple columns, as in weightedMean(price, units). */
    @Override
    public Integer findNextExpression(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts)
            throws ExpressionParseException {
        TupleArguments.Call call = TupleArguments.read(tokens, pos);
        if (!TupleSchema.isList(leftOperand) || call.arguments().size() != 2) {
            throw new ExpressionParseException("weightedMean expects a tuple list and two fields").atToken(pos);
        }
        Map<String, DataType> fields = TupleSchema.fields(leftOperand, contexts);
        valueField = numericField(fields, tokens, call.arguments().get(0));
        weightField = numericField(fields, tokens, call.arguments().get(1));
        return call.end();
    }

    private String numericField(Map<String, DataType> fields, String[] tokens, TupleArguments.Argument argument)
            throws ExpressionParseException {
        String name = tokens[argument.start()];
        TupleSchema.checkField(fields, name, argument.start());
        DataType type = fields.get(name);
        if (argument.size() != 1
                || (type != DataType.DecimalType && type != DataType.IntegerType && type != DataType.FloatType)) {
            throw new ExpressionParseException("weightedMean expects a numeric tuple field").atToken(argument.start());
        }
        return name;
    }

    public void copyFieldsFrom(WeightedMean source) {
        valueField = source.valueField;
        weightField = source.weightField;
    }

    /** Divide the weighted total by the sum of the weights using DECIMAL128. */
    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        List<?> rows = extractValues(instances, leftOperand);
        if (rows == null) {
            return new NullLiteral<>();
        }
        BigDecimal total = BigDecimal.ZERO;
        BigDecimal weights = BigDecimal.ZERO;
        for (Object row : rows) {
            if (!(row instanceof Tuple tuple)) {
                throw new InterpretException("weightedMean requires tuple rows");
            }
            Object value = tuple.get(valueField);
            Object weight = tuple.get(weightField);
            if (value == null || weight == null) {
                continue;
            }
            BigDecimal factor = decimal(weight);
            if (factor.signum() < 0) {
                throw new InterpretException("weightedMean requires non-negative weights");
            }
            if (factor.signum() != 0) {
                total = total.add(decimal(value).multiply(factor));
                weights = weights.add(factor);
            }
        }
        return weights.signum() == 0 ? new NullLiteral<>() : new DecimalLiteral(total.divide(weights, MathContext.DECIMAL128));
    }

    private static BigDecimal decimal(Object value) throws InterpretException {
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        if (value instanceof Integer integer) {
            return BigDecimal.valueOf(integer);
        }
        if (value instanceof Float floating && Float.isFinite(floating)) {
            return new BigDecimal(floating.toString());
        }
        throw new InterpretException("weightedMean requires finite numeric values");
    }

    @Override
    public String toString() {
        return leftOperand.toString().trim() + " -> weightedMean(" + valueField + ", " + weightField + ")";
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
