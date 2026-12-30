package org.dvare.expression.operation.list;

import org.dvare.annotations.Operation;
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
import org.dvare.expression.literal.NullLiteral;
import org.dvare.expression.operation.ListOperationExpression;
import org.dvare.expression.operation.OperationType;
import org.dvare.util.Tuple;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Stack;

@Operation(type = OperationType.GROUP_BY)
public class GroupBy extends ListOperationExpression {
    private String field;
    private Map<String, DataType> fields = Map.of();

    public GroupBy() {
        super(OperationType.GROUP_BY);
    }

    /** Read the name of a tuple field, such as department in groupBy(department). */
    @Override
    public Integer findNextExpression(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts)
            throws ExpressionParseException {
        TupleArguments.Call call = TupleArguments.read(tokens, pos);
        if (!TupleSchema.isList(leftOperand) || call.arguments().size() != 1) {
            throw new ExpressionParseException("groupBy expects a tuple list and one field").atToken(pos);
        }
        TupleArguments.Argument argument = call.arguments().get(0);
        field = tokens[argument.start()];
        Map<String, DataType> source = TupleSchema.fields(leftOperand, contexts);
        TupleSchema.checkField(source, field, argument.start());
        DataType keyType = source.get(field);
        if (argument.size() != 1 || keyType == null) {
            throw new ExpressionParseException("Unknown groupBy field: " + field).atToken(argument.start());
        }
        Map<String, DataType> schema = new LinkedHashMap<>();
        schema.put("key", keyType);
        schema.put("count", DataType.IntegerType);
        schema.put("rows", DataType.TupleListType);
        fields = Collections.unmodifiableMap(schema);
        return call.end();
    }

    public Map<String, DataType> getFields() {
        return fields;
    }

    public void copyFieldsFrom(GroupBy source) {
        field = source.field;
        fields = source.fields;
    }

    /** Group rows in first-seen order, preserving the rows' order within each group. */
    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        List<?> input = extractValues(instances, leftOperand);
        if (input == null) {
            return new NullLiteral<>();
        }

        Map<Object, List<Tuple>> groups = new LinkedHashMap<>();
        for (Object row : input) {
            if (!(row instanceof Tuple tuple)) {
                throw new InterpretException("groupBy requires tuple rows");
            }
            Object key = tuple.get(field);
            Object normalized = key instanceof BigDecimal decimal ? decimal.stripTrailingZeros() : key;
            groups.computeIfAbsent(normalized, ignored -> new ArrayList<>()).add(tuple);
        }

        List<Tuple> result = new ArrayList<>();
        for (List<Tuple> rows : groups.values()) {
            Map<String, Object> group = new LinkedHashMap<>();
            group.put("key", rows.get(0).get(field));
            group.put("count", rows.size());
            group.put("rows", List.copyOf(rows));
            result.add(new Tuple(group));
        }
        return new ListLiteral(result, TupleType.class);
    }

    @Override
    public String toString() {
        return leftOperand.toString().trim() + " -> groupBy(" + field + ")";
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
