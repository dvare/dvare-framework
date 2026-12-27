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
import org.dvare.expression.operation.OperationExpression;
import org.dvare.expression.operation.OperationType;
import org.dvare.expression.veriable.VariableExpression;
import org.dvare.parser.ExpressionParser;
import org.dvare.util.Tuple;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Stack;

@Operation(type = OperationType.TUPLE_LIST)
public class TupleListOperation extends ListOperationExpression {
    private Map<String, DataType> fields = Map.of();
    private final Set<String> inputContexts = new LinkedHashSet<>();

    public TupleListOperation() {
        this(OperationType.TUPLE_LIST);
    }

    protected TupleListOperation(OperationType operationType) {
        super(operationType);
    }

    @Override
    public Integer parse(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts)
            throws ExpressionParseException {
        TupleArguments.Call call = TupleArguments.read(tokens, pos + 1);
        if (call.arguments().isEmpty()) {
            throw new ExpressionParseException("Expected at least one tuple field").atToken(call.end());
        }
        ExpressionParser parser = new ExpressionParser(configurationRegistry);
        Map<String, DataType> schema = new LinkedHashMap<>();
        for (TupleArguments.Argument argument : call.arguments()) {
            int end = argument.end();
            String name;
            if (argument.size() >= 3 && "AS".equalsIgnoreCase(tokens[end - 2])) {
                name = tokens[end - 1];
                end -= 2;
            } else if (argument.size() == 1) {
                String source = tokens[argument.start()];
                name = source.substring(source.lastIndexOf('.') + 1);
            } else {
                throw new ExpressionParseException("Use AS to name a calculated tuple field").atToken(end);
            }
            if (!name.matches("[a-zA-Z_][a-zA-Z_0-9]*") || schema.containsKey(name)) {
                throw new ExpressionParseException("Invalid or duplicate tuple field " + name).atToken(argument.end() - 1);
            }
            Expression expression = parser.parseArgument(tokens, argument.start(), end, contexts);
            rightOperand.add(expression);
            collectInputContexts(expression);
            schema.put(name, TupleSchema.typeOf(expression, contexts));
        }
        fields = java.util.Collections.unmodifiableMap(schema);
        stack.push(this);
        return call.end();
    }

    private void collectInputContexts(Expression expression) {
        if (expression instanceof VariableExpression<?> variable) {
            inputContexts.add(variable.getOperandType());
        } else if (expression instanceof OperationExpression operation) {
            collectInputContexts(operation.getLeftOperand());
            collectInputContexts(operation.getRightOperand());
            if (operation instanceof org.dvare.expression.operation.ChainOperationExpression chain) {
                chain.getRightListOperand().forEach(this::collectInputContexts);
            }
        }
    }

    public Map<String, DataType> getFields() {
        return fields;
    }

    public void copyFieldsFrom(TupleListOperation source) {
        fields = source.fields;
        inputContexts.addAll(source.inputContexts);
    }

    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        String batchContext = null;
        for (String name : inputContexts) {
            if (instances.getInstance(name) instanceof List<?>) {
                if (batchContext != null) {
                    throw new InterpretException("TupleList requires fields from one batch context");
                }
                batchContext = name;
            }
        }
        if (batchContext == null && inputContexts.isEmpty() && instances.getInstance("self") instanceof List<?>) {
            batchContext = "self";
        }
        if (batchContext == null) {
            return new ListLiteral(List.of(buildTuple(instances)), TupleType.class);
        }
        List<?> rows = (List<?>) instances.getInstance(batchContext);
        List<Tuple> tuples = new ArrayList<>();
        for (Object row : rows) {
            InstancesBinding local = new InstancesBinding(new java.util.HashMap<>(instances.getInstances()));
            local.addInstance(batchContext, row);
            tuples.add(buildTuple(local));
        }
        return new ListLiteral(tuples, TupleType.class);
    }

    protected Tuple buildTuple(InstancesBinding instances) throws InterpretException {
        Map<String, Object> values = new LinkedHashMap<>();
        int index = 0;
        for (String name : fields.keySet()) {
            values.put(name, rightOperand.get(index++).interpret(instances).getValue());
        }
        return new Tuple(values);
    }

    @Override
    public String toString() {
        List<String> arguments = new ArrayList<>();
        int index = 0;
        for (String name : fields.keySet()) {
            arguments.add(rightOperand.get(index++).toString().trim() + " AS " + name);
        }
        return getSymbols().get(0) + "(" + String.join(", ", arguments) + ")";
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
