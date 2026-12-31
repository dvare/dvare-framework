package org.dvare.expression.operation.list;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.binding.model.TypeBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.dvare.expression.datatype.DataType;
import org.dvare.expression.datatype.DataTypeExpression;
import org.dvare.expression.datatype.ListType;
import org.dvare.expression.literal.ListLiteral;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.literal.NullLiteral;
import org.dvare.expression.operation.ListItemExpression;
import org.dvare.expression.operation.ListLiteralOperationExpression;
import org.dvare.expression.operation.utility.PrintOperation;
import org.dvare.expression.operation.ListOperationExpression;
import org.dvare.expression.operation.OperationType;
import org.dvare.parser.ExpressionParser;
import org.dvare.util.DataTypeMapping;
import org.dvare.util.Tuple;

import java.util.ArrayList;
import java.util.List;
import java.util.Stack;

/** Shared argument parsing for map and filter, including named tuple fields. */
public abstract class RowOperation extends ListOperationExpression {
    private String tupleScope;
    private String itemName;
    private DataType itemType;
    protected DataType resultType;

    protected RowOperation(OperationType operation) {
        super(operation);
    }

    @Override
    public Integer findNextExpression(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts)
            throws ExpressionParseException {
        TupleArguments.Call call = TupleArguments.read(tokens, pos);
        if (call.arguments().size() != 1) {
            throw new ExpressionParseException(getSymbols().get(0) + " expects one expression").atToken(pos);
        }
        int start = call.arguments().get(0).start();
        boolean binding = OperationType.BINDING.getTokens().contains(tokens[start]);
        boolean scoped = binding && start + 2 < call.end() && "|".equals(tokens[start + 2]);
        ContextsBinding local;
        if (TupleSchema.isList(leftOperand) && (!binding || scoped)) {
            tupleScope = "self";
            if (scoped) {
                if (!tokens[start + 1].matches("[a-zA-Z_][a-zA-Z_0-9]*(:TupleType)?") || start + 3 >= call.end()) {
                    throw new ExpressionParseException("Expected a tuple binding followed by | and an expression").atToken(start);
                }
                tupleScope = tokens[start + 1].split(":", 2)[0];
                start += 3;
            }
            local = TupleSchema.rowTypes(contexts, TupleSchema.fields(leftOperand, contexts), tupleScope);
        } else {
            local = contexts.nestedScope();
            for (String name : contexts.getContextNames()) {
                local.addContext(name, new TypeBinding(contexts.getContext(name)));
            }
            Expression source = leftOperand;
            while (source instanceof PrintOperation print) {
                source = print.getLeftOperand();
            }
            if (!binding && source instanceof ListLiteralOperationExpression
                    && findDataObject("x", local).type == null) {
                DataType element = inferredType(source, local);
                TypeBinding items = local.getContexts().computeIfAbsent("tmp", name -> new TypeBinding());
                items.addTypes("x", element == null ? DataType.NullType : element);
            }
            if (scoped) {
                bindItem(tokens, start, call.end(), local);
                start += 3;
            }
        }
        ExpressionParser parser = new ExpressionParser(configurationRegistry);
        Expression argument = parser.parseArgument(tokens, start, call.end(), local);
        rightOperand.add(argument);
        resultType = TupleSchema.inferredType(argument, local);
        validatePredicate(start);
        return call.end();
    }

    /** Reject a known non-boolean predicate such as filter(units) during parsing. */
    protected void validatePredicate(int token) throws ExpressionParseException {
        boolean predicate = switch (operationType) {
            case FIND_FIRST, FIND_LAST, PARTITION, FILTER, ALL_MATCH, ANY_MATCH, NONE_MATCH -> true;
            default -> false;
        };
        if (predicate && resultType != null && resultType != DataType.BooleanType
                && resultType != DataType.NullType) {
            throw new ExpressionParseException(getSymbols().get(0) + " predicate must return a boolean")
                    .atToken(token);
        }
    }

    /** Bind an item such as {@code let n | n > 0} using its declared or inferred type. */
    private void bindItem(String[] tokens, int start, int end, ContextsBinding local) throws ExpressionParseException {
        String declaration = tokens[start + 1];
        String[] parts = declaration.split(":", 2);
        if (!parts[0].matches("[a-zA-Z_][a-zA-Z_0-9]*") || start + 3 >= end) {
            throw new ExpressionParseException("Expected an item binding and an expression").atToken(start + 1);
        }
        itemName = parts[0];
        itemType = parts.length == 2 ? DataType.valueOf(parts[1]) : inferredType(leftOperand, local);
        if (itemType == null || itemType == DataType.NullType) {
            throw new ExpressionParseException("Specify an item type for " + itemName).atToken(start + 1);
        }
        TypeBinding items = local.getContexts().computeIfAbsent("tmp", name -> new TypeBinding());
        items.addTypes(itemName, itemType);
        items.setTupleFields(itemName, TupleSchema.fields(leftOperand, local));
    }

    public void copyScopeFrom(RowOperation source) {
        tupleScope = source.tupleScope;
        itemName = source.itemName;
        itemType = source.itemType;
        resultType = source.resultType;
    }

    /** Bind one item at a time, for example {@code map(price * 2)}. */
    protected Evaluation evaluator(InstancesBinding instances) {
        Expression expression = rightOperand.get(0);
        if (tupleScope == null) {
            return new ListItemExpression(expression, instances, itemName)::evaluate;
        }
        return item -> {
            if (!(item instanceof Tuple tuple)) {
                throw new InterpretException("Expected a tuple row");
            }
            return expression.interpret(TupleSchema.rowData(instances, tuple, tupleScope));
        };
    }

    protected static int closingParenthesis(String[] tokens, int opening) throws ExpressionParseException {
        return TupleArguments.read(tokens, opening).end();
    }

    protected static DataType inferredType(Expression expression, ContextsBinding contexts) {
        return TupleSchema.inferredType(expression, contexts);
    }

    /** Map preserves null entries. Collect skips missing results. */
    protected ListLiteral mappedValues(List<?> values, Evaluation mapping, boolean skipNulls) throws InterpretException {
        Class<? extends DataTypeExpression> type = resultType == null
                ? ListType.class : DataTypeMapping.getDataTypeClass(resultType);
        List<Object> results = new ArrayList<>(values.size());
        for (Object value : values) {
            LiteralExpression<?> result = mapping.evaluate(value);
            if (!(result instanceof NullLiteral)) {
                type = result.getType();
            }
            if (!skipNulls || result.getValue() != null) {
                results.add(result.getValue());
            }
        }
        return new ListLiteral(results, type);
    }

    @FunctionalInterface
    protected interface Evaluation {
        LiteralExpression<?> evaluate(Object item) throws InterpretException;
    }

    @Override
    public String toString() {
        if (itemName == null && (tupleScope == null || "self".equals(tupleScope))) {
            return super.toString();
        }
        String declaration = itemName == null ? tupleScope + ":TupleType" : itemName + ":" + itemType;
        return leftOperand.toString().trim() + " -> " + getSymbols().get(0) + "(let " + declaration
                + " | " + rightOperand.get(0).toString().trim() + ")";
    }
}
