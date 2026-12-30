package org.dvare.expression.operation.list;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.datatype.DataType;
import org.dvare.expression.datatype.TupleType;
import org.dvare.expression.literal.ListLiteral;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.literal.LiteralType;
import org.dvare.expression.literal.NullLiteral;
import org.dvare.expression.operation.AggregationOperationExpression;
import org.dvare.expression.operation.ListOperationExpression;
import org.dvare.expression.operation.OperationType;
import org.dvare.expression.operation.aggregation.Mean;
import org.dvare.expression.operation.aggregation.Sum;
import org.dvare.expression.veriable.VariableExpression;
import org.dvare.util.DataTypeMapping;
import org.dvare.util.Tuple;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Stack;

/** Shared projection and grouping for named and positional rows. */
public abstract class FieldAggregate extends ListOperationExpression {
    private String field;
    private Map<String, DataType> schema;

    protected FieldAggregate(OperationType type) {
        super(type);
    }

    public String getField() {
        return field;
    }

    public FieldAggregate copy() {
        FieldAggregate copy = (FieldAggregate) configurationRegistry.getOperation(getSymbols().get(0));
        copy.field = field;
        copy.schema = schema;
        return copy;
    }

    @Override
    public Integer findNextExpression(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts)
            throws ExpressionParseException {
        TupleArguments.Call call = TupleArguments.read(tokens, pos);
        schema = TupleSchema.fields(leftOperand, contexts);
        if (schema.isEmpty() || call.arguments().size() != 1 || call.arguments().get(0).size() != 1) {
            throw new ExpressionParseException(getSymbols().get(0) + " expects a row list and one field").atToken(pos);
        }
        int index = call.arguments().get(0).start();
        field = columnName(tokens[index], index);
        TupleSchema.checkField(schema, field, index);
        return call.end();
    }

    /** Resolve a unique source name such as units in Pair(code, units) to its position. */
    private String columnName(String name, int index) throws ExpressionParseException {
        if (schema.containsKey(name) || !(leftOperand instanceof PositionalTupleListOperation source)) {
            return name;
        }
        String result = null;
        int column = 0;
        for (String position : schema.keySet()) {
            Expression input = source.getRightListOperand().get(column++);
            if (input instanceof VariableExpression<?> variable && variable.getName().equals(name)) {
                if (result != null) {
                    throw new ExpressionParseException("Ambiguous column " + name + ", use its position").atToken(index);
                }
                result = position;
            }
        }
        return result == null ? name : result;
    }

    /** Preserve source columns for complete rows and expose key/count for grouped counts. */
    Map<String, DataType> fields() {
        if (operationType != OperationType.COUNT_BY) {
            return schema;
        }
        Map<String, DataType> result = new LinkedHashMap<>();
        result.put("key", schema.get(field));
        result.put("count", DataType.IntegerType);
        return Collections.unmodifiableMap(result);
    }

    private Object value(Object row) throws InterpretException {
        if (row instanceof Tuple tuple) {
            return tuple.get(field);
        }
        TupleFieldPosition position = switch (field) {
            case "left" -> TupleFieldPosition.FIRST;
            case "middle" -> TupleFieldPosition.MIDDLE;
            case "right" -> TupleFieldPosition.LAST;
            default -> throw new InterpretException("Unknown positional field " + field);
        };
        return position.readField(row);
    }

    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        List<?> rows = extractValues(instances, leftOperand);
        if (rows == null) {
            return new NullLiteral<>();
        }
        return switch (operationType) {
            case SUM_BY, MEAN_BY -> aggregate(rows, instances);
            case MAX_BY, MIN_BY -> extreme(rows);
            case DISTINCT_BY, COUNT_BY -> group(rows);
            default -> throw new IllegalStateException(operationType.name());
        };
    }

    /** Delegate precision, overflow and null handling to the existing column operations. */
    private LiteralExpression<?> aggregate(List<?> rows, InstancesBinding instances) throws InterpretException {
        List<Object> column = new ArrayList<>(rows.size());
        for (Object row : rows) {
            column.add(value(row));
        }
        AggregationOperationExpression operation = operationType == OperationType.SUM_BY ? new Sum() : new Mean();
        operation.setLeftOperand(new ListLiteral(column, DataTypeMapping.getDataTypeClass(schema.get(field))));
        return operation.interpret(instances);
    }

    /** Keep the first row on ties and ignore missing comparison values. */
    @SuppressWarnings("unchecked")
    private LiteralExpression<?> extreme(List<?> rows) throws InterpretException {
        Object best = null;
        Object selected = null;
        for (Object row : rows) {
            Object candidate = value(row);
            if (candidate == null) {
                continue;
            }
            if (!(candidate instanceof Comparable<?>) || best != null && !best.getClass().equals(candidate.getClass())) {
                throw new InterpretException("Expected comparable values for " + field);
            }
            int order = best == null ? 0 : ((Comparable<Object>) candidate).compareTo(best);
            if (best == null || (operationType == OperationType.MAX_BY ? order > 0 : order < 0)) {
                best = candidate;
                selected = row;
            }
        }
        return selected == null ? new NullLiteral<>() : LiteralType.getLiteralExpression(selected, dataTypeExpression);
    }

    /** Produce stable first-seen rows or key/count tuples, including a group for null. */
    private ListLiteral group(List<?> rows) throws InterpretException {
        Map<Object, Object> first = new LinkedHashMap<>();
        Map<Object, Integer> counts = new LinkedHashMap<>();
        for (Object row : rows) {
            Object key = value(row);
            Object normalized = key instanceof BigDecimal decimal ? decimal.stripTrailingZeros() : key;
            first.putIfAbsent(normalized, row);
            if (operationType == OperationType.COUNT_BY) {
                counts.merge(normalized, 1, Integer::sum);
            }
        }
        if (operationType == OperationType.DISTINCT_BY) {
            return new ListLiteral(new ArrayList<>(first.values()), dataTypeExpression);
        }
        List<Tuple> result = new ArrayList<>();
        for (Map.Entry<Object, Integer> group : counts.entrySet()) {
            Map<String, Object> fields = new LinkedHashMap<>();
            fields.put("key", value(first.get(group.getKey())));
            fields.put("count", group.getValue());
            result.add(new Tuple(fields));
        }
        return new ListLiteral(result, TupleType.class);
    }

    @Override
    public String toString() {
        return leftOperand.toString().trim() + " -> " + getSymbols().get(0) + "(" + field + ")";
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
