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
import org.dvare.expression.operation.ListOperationExpression;
import org.dvare.expression.operation.OperationType;
import org.dvare.util.DataTypeMapping;
import org.dvare.util.Tuple;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Stack;

@Operation(type = OperationType.TUPLE_SELECT)
public class TupleSelect extends ListOperationExpression {
    private Map<String, DataType> fields = Map.of();

    public TupleSelect() {
        super(OperationType.TUPLE_SELECT);
    }

    @Override
    public Integer findNextExpression(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts)
            throws ExpressionParseException {
        Map<String, DataType> source = TupleSchema.fields(leftOperand, contexts);
        TupleArguments.Call call = TupleArguments.read(tokens, pos);
        if (!TupleSchema.isList(leftOperand) || source.isEmpty() || call.arguments().isEmpty()) {
            throw new ExpressionParseException("select expects a tuple list and at least one field").atToken(pos);
        }
        Map<String, DataType> selected = new LinkedHashMap<>();
        for (TupleArguments.Argument argument : call.arguments()) {
            String name = tokens[argument.start()];
            TupleSchema.checkField(source, name, argument.start());
            if (argument.size() != 1 || selected.putIfAbsent(name, source.get(name)) != null) {
                throw new ExpressionParseException("Expected a distinct tuple field").atToken(argument.start());
            }
        }
        fields = java.util.Collections.unmodifiableMap(selected);
        return call.end();
    }

    public Map<String, DataType> getFields() {
        return fields;
    }

    public void copyFieldsFrom(TupleSelect source) {
        fields = source.fields;
    }

    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        List<?> tuples = extractValues(instances, leftOperand);
        if (fields.size() == 1) {
            String field = fields.keySet().iterator().next();
            List<Object> values = new ArrayList<>();
            for (Object tuple : tuples) {
                values.add(((Tuple) tuple).get(field));
            }
            return new ListLiteral(values, DataTypeMapping.getDataTypeClass(fields.get(field)));
        }
        List<Tuple> values = new ArrayList<>();
        for (Object row : tuples) {
            Tuple tuple = (Tuple) row;
            Map<String, Object> selected = new LinkedHashMap<>();
            fields.keySet().forEach(name -> selected.put(name, tuple.get(name)));
            values.add(new Tuple(selected));
        }
        return new ListLiteral(values, TupleType.class);
    }

    @Override
    public String toString() {
        return leftOperand.toString().trim() + " -> select(" + String.join(", ", fields.keySet()) + ")";
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
