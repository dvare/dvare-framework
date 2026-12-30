package org.dvare.expression.operation.list;

import org.dvare.annotations.Operation;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.literal.ListLiteral;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.literal.NullLiteral;
import org.dvare.expression.operation.ListItemExpression;
import org.dvare.expression.operation.ListOperationExpression;
import org.dvare.expression.operation.OperationType;
import org.dvare.parser.ExpressionParser;
import org.dvare.util.Pair;
import org.dvare.util.Triple;
import org.dvare.util.Tuple;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Stack;

/**
 * @author Muhammad Hammad
 * @since 2016-06-30
 */
@Operation(type = OperationType.SORT)
public class SortOperation extends ListOperationExpression {
    private enum Direction {
        ASC, DESC;

        static Direction parse(String token) {
            return switch (token.toUpperCase(Locale.ROOT)) {
                case "ASC" -> ASC;
                case "DESC" -> DESC;
                default -> null;
            };
        }
    }

    private final List<Direction> directions = new ArrayList<>();

    public SortOperation() {
        super(OperationType.SORT);
    }

    public void copyDirectionsFrom(SortOperation source) {
        directions.addAll(source.directions);
    }

    @Override
    public Integer findNextExpression(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts)
            throws ExpressionParseException {
        boolean tupleList = TupleSchema.isList(leftOperand);
        TupleArguments.Call call = TupleArguments.read(tokens, pos);
        ExpressionParser parser = new ExpressionParser(configurationRegistry);
        if (tupleList) {
            contexts = TupleSchema.rowTypes(contexts, TupleSchema.fields(leftOperand, contexts), "self");
        }
        for (TupleArguments.Argument argument : call.arguments()) {
            int end = argument.end();
            Direction direction = Direction.parse(tokens[end - 1]);
            if (direction != null && (argument.size() > 1 || !tupleList)) {
                end--;
            } else {
                direction = Direction.ASC;
            }
            directions.add(direction);
            if (end == argument.start() && call.arguments().size() == 1) {
                continue;
            }
            if (!tupleList && !OperationType.BINDING.getTokens().contains(tokens[argument.start()])) {
                throw new ExpressionParseException("Expected a binding or ASC/DESC").atToken(argument.start());
            }
            rightOperand.add(parser.parseArgument(tokens, argument.start(), end, contexts));
        }
        return call.end();
    }

    @Override
    public String toString() {
        if (directions.isEmpty()) {
            return super.toString();
        }
        List<String> criteria = new ArrayList<>();
        for (int index = 0; index < directions.size(); index++) {
            String key = rightOperand.isEmpty() ? "" : rightOperand.get(index).toString().trim() + " ";
            criteria.add(key + directions.get(index).name());
        }
        return leftOperand.toString().trim() + " -> sort(" + String.join(", ", criteria) + ")";
    }

    private record SortRow(Object value, List<Object> keys) {}

    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        List<?> values = extractValues(instances, leftOperand);
        if (values == null) {
            return new NullLiteral<>();
        }
        List<ListItemExpression> criteria = TupleSchema.isList(leftOperand) ? List.of()
                : rightOperand.stream().map(expression -> new ListItemExpression(expression, instances)).toList();
        List<SortRow> rows = new ArrayList<>(values.size());
        for (Object value : values) {
            if (value == null && directions.isEmpty()) {
                continue;
            }
            rows.add(new SortRow(value, sortKeys(value, instances, criteria)));
        }
        try {
            rows.sort(comparator());
        } catch (IllegalArgumentException | ClassCastException error) {
            throw new InterpretException("Sort keys must be comparable values of the same type", error);
        }
        return new ListLiteral(rows.stream().map(SortRow::value).toList(), dataTypeExpression);
    }

    /** Evaluate each key once per row, before sorting. */
    private List<Object> sortKeys(Object value, InstancesBinding instances, List<ListItemExpression> criteria)
            throws InterpretException {
        List<Object> keys = new ArrayList<>();
        if (rightOperand.isEmpty()) {
            boolean row = value instanceof Tuple || value instanceof Pair<?, ?> || value instanceof Triple<?, ?, ?>;
            keys.add(row ? TupleFieldPosition.FIRST.readField(value) : value);
        } else if (value instanceof Tuple tuple) {
            InstancesBinding row = TupleSchema.rowData(instances, tuple, "self");
            for (Expression criterion : rightOperand) {
                keys.add(criterion.interpret(row).getValue());
            }
        } else {
            for (ListItemExpression criterion : criteria) {
                keys.add(criterion.evaluate(value).getValue());
            }
        }
        return keys;
    }

    /** Compare subsequent keys only on ties, with nulls last in either direction. */
    private Comparator<SortRow> comparator() {
        Comparator<SortRow> comparator = (left, right) -> 0;
        for (int index = 0; index < Math.max(1, directions.size()); index++) {
            int key = index;
            Direction direction = directions.isEmpty() ? Direction.ASC : directions.get(index);
            Comparator<Object> keyComparator = direction == Direction.DESC
                    ? (left, right) -> compareKeys(right, left)
                    : SortOperation::compareKeys;
            comparator = comparator.thenComparing(row -> row.keys().get(key), Comparator.nullsLast(keyComparator));
        }
        return comparator;
    }

    @SuppressWarnings("unchecked")
    private static int compareKeys(Object left, Object right) {
        if (!left.getClass().equals(right.getClass()) || !(left instanceof Comparable<?> comparable)) {
            throw new IllegalArgumentException("Incompatible sort keys");
        }
        return ((Comparable<Object>) comparable).compareTo(right);
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
