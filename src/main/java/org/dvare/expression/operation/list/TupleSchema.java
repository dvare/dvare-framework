package org.dvare.expression.operation.list;

import org.dvare.annotations.Type;
import org.dvare.binding.data.DataRow;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.binding.model.TypeBinding;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.dvare.expression.FunctionExpression;
import org.dvare.expression.BooleanExpression;
import org.dvare.expression.operation.ConditionOperationExpression;
import org.dvare.expression.operation.utility.RuleCall;
import org.dvare.expression.operation.utility.PrintOperation;
import org.dvare.expression.operation.utility.LeftPriority;
import org.dvare.expression.datatype.DataType;
import org.dvare.expression.datatype.TupleType;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.operation.ArithmeticOperationExpression;
import org.dvare.expression.operation.ChainOperationExpression;
import org.dvare.expression.operation.ListLiteralOperationExpression;
import org.dvare.expression.operation.OperationExpression;
import org.dvare.expression.operation.OperationType;
import org.dvare.expression.operation.predefined.ToPair;
import org.dvare.expression.operation.predefined.ToTriple;
import org.dvare.expression.operation.utility.ExpressionSeparator;
import org.dvare.expression.veriable.ListVariable;
import org.dvare.expression.veriable.VariableExpression;
import org.dvare.parser.NameDiagnostics;
import org.dvare.util.Tuple;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class TupleSchema {
    private TupleSchema() {}

    public static Map<String, DataType> fields(Expression source, ContextsBinding contexts) {
        if (source instanceof ExpressionSeparator separator) {
            return fields(separator.getRightOperand(), contexts);
        }
        if (source instanceof MapOperation map) {
            return fields(map.mapper(), contexts);
        }
        if (source instanceof PositionalTupleListOperation rows) {
            return positionalFields(rows.getRightListOperand(), contexts);
        }
        if (source instanceof ToPair || source instanceof ToTriple) {
            return positionalFields(((ChainOperationExpression) source).getRightListOperand(), contexts);
        }
        if (source instanceof TupleListOperation tuple) {
            return tuple.getFields();
        }
        if (source instanceof TupleSelect select) {
            return select.getFields();
        }
        if (source instanceof FieldAggregate aggregate) {
            return aggregate.fields();
        }
        if (source instanceof GroupBy groups) {
            return groups.getFields();
        }
        if (source instanceof VariableExpression<?> variable) {
            TypeBinding binding = contexts.getContext(variable.getOperandType());
            return binding == null ? Map.of() : binding.getTupleFields(variable.getName());
        }
        if (source instanceof PrintOperation || source instanceof FilterOperation || source instanceof SortOperation || source instanceof First
                || source instanceof FindOperation || source instanceof Last || source instanceof GetItem || source instanceof Reverse || source instanceof DistinctOperation || source instanceof ListSliceOperation) {
            return fields(((OperationExpression) source).getLeftOperand(), contexts);
        }
        return Map.of();
    }

    private static Map<String, DataType> positionalFields(List<Expression> columns, ContextsBinding contexts) {
        if (columns.size() < 2) {
            return Map.of();
        }
        Map<String, DataType> types = new LinkedHashMap<>();
        types.put("left", inferredType(columns.get(0), contexts));
        if (columns.size() == 3) {
            types.put("middle", inferredType(columns.get(1), contexts));
        }
        types.put("right", inferredType(columns.get(columns.size() - 1), contexts));
        return types;
    }

    public static void checkField(Map<String, DataType> fields, String name, int token)
            throws ExpressionParseException {
        if (!fields.isEmpty() && !fields.containsKey(name)) {
            throw NameDiagnostics.unknownField(name, fields.keySet(), token);
        }
    }

    static DataType typeOf(Expression expression, ContextsBinding contexts) throws ExpressionParseException {
        DataType type = inferredType(expression, contexts);
        if (type == null) {
            throw new ExpressionParseException("Cannot determine tuple field type for " + expression);
        }
        return type;
    }

    /** Return the known result type, or defer to the actual mapped values. */
    public static DataType inferredType(Expression expression, ContextsBinding contexts) {
        if (expression instanceof OperationExpression operation
                && operation.getLeftOperand() instanceof FunctionExpression function
                && function.getBinding() != null && function.getBinding().getReturnType() != null) {
            Type result = function.getBinding().getReturnType().getAnnotation(Type.class);
            return result == null ? null : result.dataType();
        }
        if (expression instanceof RuleCall call) {
            return inferredType(call.definition().body(), contexts);
        }
        if (expression instanceof BooleanExpression) {
            return DataType.BooleanType;
        }
        if (expression instanceof PrintOperation print) {
            return inferredType(print.getLeftOperand(), contexts);
        }
        if (expression instanceof LeftPriority group) {
            return inferredType(group.getLeftOperand(), contexts);
        }
        if (expression instanceof ConditionOperationExpression decision) {
            DataType yes = inferredType(decision.getThenOperand(), contexts);
            DataType no = inferredType(decision.getElseOperand(), contexts);
            return yes == no ? yes : null;
        }
        Type type = null;
        if (expression instanceof VariableExpression<?> variable) {
            type = variable.getType().getAnnotation(Type.class);
        } else if (expression instanceof LiteralExpression<?> literal) {
            type = literal.getType().getAnnotation(Type.class);
        } else if (expression instanceof ListLiteralOperationExpression list) {
            for (Expression element : list.getRightListOperand()) {
                DataType elementType = inferredType(element, contexts);
                if (elementType != null && elementType != DataType.NullType) {
                    return elementType;
                }
            }
        } else if (expression instanceof OperationExpression operation) {
            switch (operation.getOperationType()) {
                case TO_KEY, TO_LEFT, TO_MIDDLE, TO_RIGHT, TO_VALUE:
                    String position = switch (operation.getOperationType()) {
                        case TO_KEY, TO_LEFT -> "left";
                        case TO_MIDDLE -> "middle";
                        default -> "right";
                    };
                    return fields(operation.getLeftOperand(), contexts).get(position);
                case TO_TUPLE:
                    return DataType.TupleType;
                case TO_PAIR:
                    return DataType.PairType;
                case TO_TRIPLE:
                    return DataType.TripleType;
                case CAPITALIZE, TITLE_CASE, REPEAT, PAD_LEFT, SUBSTRING_BEFORE, SUBSTRING_AFTER,
                        TO_STRING, SHORTEST, LONGEST, TO_UPPER_CASE, TO_LOWER_CASE, TRIM, SUBSTRING, PREPEND, APPEND, REPLACE:
                    return DataType.StringType;
                case WORD_COUNT, TO_INTEGER, LENGTH, GET_YEAR, COUNT:
                    return DataType.IntegerType;
                case TO_DECIMAL, ROUND, WEIGHTED_MEAN:
                    return DataType.DecimalType;
                case EQUAL, NOT_EQUAL, GREATER, GREATER_EQUAL, LESS, LESS_EQUAL, IN, NOT_IN, BETWEEN,
                        AND, OR, NOT, MATCHES, IMPLIES, TO_Boolean, IS_BLANK, IS_NULL, CONTAINS, STARTS_WITH, ENDS_WITH:
                    return DataType.BooleanType;
                default:
                    if (operation instanceof ArithmeticOperationExpression) {
                        return inferredType(operation.getLeftOperand(), contexts);
                    }
            }
        }
        return type == null ? null : type.dataType();
    }

    /** Make tuple fields visible while keeping parameters such as tmp.minimumPrice in scope. */
    static ContextsBinding rowTypes(ContextsBinding outer, Map<String, DataType> fields, String scope) {
        ContextsBinding described = outer.nestedScope();
        described.getContexts().putAll(outer.getContexts());
        described.removeContext("self");
        TypeBinding binding = new TypeBinding();
        fields.forEach(binding::addTypes);
        described.addContext(scope, binding);
        return described;
    }

    static InstancesBinding rowData(InstancesBinding outer, Tuple row, String scope) {
        InstancesBinding local = outer.childScope();
        local.removeInstance("self");
        local.addInstance(scope, new DataRow(row.fields()));
        return local;
    }

    public static boolean isList(Expression source) {
        if (source instanceof ExpressionSeparator separator) {
            return isList(separator.getRightOperand());
        }
        if (source instanceof MapOperation map) {
            return map.mapper() instanceof ToTuple;
        }
        if (source instanceof ToTuple) {
            return false;
        }
        if (source instanceof FieldAggregate aggregate) {
            return aggregate.getOperationType() == OperationType.COUNT_BY
                    || aggregate.getOperationType() == OperationType.DISTINCT_BY && isList(aggregate.getLeftOperand());
        }
        if (source instanceof TupleListOperation || source instanceof GroupBy) {
            return true;
        }
        if (source instanceof TupleSelect select) {
            return select.getFields().size() > 1;
        }
        if (source instanceof ListVariable list) {
            return list.getType() == TupleType.class;
        }
        if (source instanceof PrintOperation || source instanceof Reverse || source instanceof SortOperation || source instanceof FilterOperation || source instanceof DistinctOperation || source instanceof ListSliceOperation) {
            return isList(((OperationExpression) source).getLeftOperand());
        }
        return false;
    }
}
