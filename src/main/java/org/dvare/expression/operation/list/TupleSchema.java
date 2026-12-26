package org.dvare.expression.operation.list;

import org.dvare.annotations.Type;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.binding.model.TypeBinding;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.dvare.expression.datatype.DataType;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.operation.ArithmeticOperationExpression;
import org.dvare.expression.operation.OperationExpression;
import org.dvare.expression.veriable.VariableExpression;
import org.dvare.util.Tuple;

import java.util.Map;

public final class TupleSchema {
    private TupleSchema() {}

    public static Map<String, DataType> fields(Expression source, ContextsBinding contexts) {
        if (source instanceof TupleListOperation tuple) {
            return tuple.getFields();
        }
        if (source instanceof TupleSelect select) {
            return select.getFields();
        }
        if (source instanceof VariableExpression<?> variable) {
            TypeBinding binding = contexts.getContext(variable.getOperandType());
            return binding == null ? Map.of() : binding.getTupleFields(variable.getName());
        }
        if (source instanceof FilterOperation || source instanceof SortOperation || source instanceof First
                || source instanceof Last || source instanceof GetItem || source instanceof DistinctOperation) {
            return fields(((OperationExpression) source).getLeftOperand(), contexts);
        }
        return Map.of();
    }

    public static void checkField(Map<String, DataType> fields, String name, int token)
            throws ExpressionParseException {
        if (!fields.isEmpty() && !fields.containsKey(name)) {
            throw new ExpressionParseException("Unknown tuple field: " + name).atToken(token);
        }
    }

    static DataType typeOf(Expression expression) throws ExpressionParseException {
        Type type = null;
        if (expression instanceof VariableExpression<?> variable) {
            type = variable.getType().getAnnotation(Type.class);
        } else if (expression instanceof LiteralExpression<?> literal) {
            type = literal.getType().getAnnotation(Type.class);
        } else if (expression instanceof OperationExpression operation) {
            switch (operation.getOperationType()) {
                case TO_STRING, TO_UPPER_CASE, TO_LOWER_CASE, TRIM, SUBSTRING, PREPEND, APPEND, REPLACE:
                    return DataType.StringType;
                case TO_INTEGER, LENGTH, GET_YEAR:
                    return DataType.IntegerType;
                case TO_DECIMAL, ROUND:
                    return DataType.DecimalType;
                case TO_Boolean, IS_BLANK, IS_NULL, CONTAINS, STARTS_WITH, ENDS_WITH:
                    return DataType.BooleanType;
                default:
                    if (operation instanceof ArithmeticOperationExpression) {
                        return typeOf(operation.getLeftOperand());
                    }
            }
        }
        if (type == null) {
            throw new ExpressionParseException("Cannot determine tuple field type for " + expression);
        }
        return type.dataType();
    }

    static ContextsBinding rowTypes(Map<String, DataType> fields) {
        return rowTypes(fields, "self");
    }

    static ContextsBinding rowTypes(Map<String, DataType> fields, String scope) {
        ContextsBinding described = new ContextsBinding();
        TypeBinding binding = new TypeBinding();
        fields.forEach(binding::addTypes);
        described.addContext(scope, binding);
        return described;
    }

    static InstancesBinding rowData(Tuple row) {
        return rowData(row, "self");
    }

    static InstancesBinding rowData(Tuple row, String scope) {
        org.dvare.binding.data.DataRow data = new org.dvare.binding.data.DataRow(
                new java.util.LinkedHashMap<>(row.fields()));
        return new InstancesBinding(new java.util.HashMap<>(Map.of(scope, data)));
    }

    public static boolean isList(Expression source) {
        if (source instanceof ToTuple) {
            return false;
        }
        if (source instanceof TupleListOperation) {
            return true;
        }
        if (source instanceof TupleSelect select) {
            return select.getFields().size() > 1;
        }
        if (source instanceof org.dvare.expression.veriable.ListVariable list) {
            return list.getType() == org.dvare.expression.datatype.TupleType.class;
        }
        if (source instanceof SortOperation || source instanceof FilterOperation || source instanceof DistinctOperation) {
            return isList(((OperationExpression) source).getLeftOperand());
        }
        return false;
    }
}
