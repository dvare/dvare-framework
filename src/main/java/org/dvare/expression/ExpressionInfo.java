package org.dvare.expression;

import org.dvare.annotations.Type;
import org.dvare.expression.datatype.DataType;
import org.dvare.expression.literal.ListLiteral;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.operation.*;
import org.dvare.expression.operation.list.TupleSelect;
import org.dvare.expression.operation.utility.BindingOperation;
import org.dvare.expression.operation.utility.RuleCall;
import org.dvare.expression.veriable.ListVariable;
import org.dvare.expression.veriable.VariableExpression;
import org.dvare.util.DataTypeMapping;

import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.dvare.expression.datatype.DataType.*;

/** Immutable metadata collected from a parsed expression without reading runtime inputs. */
public record ExpressionInfo(Set<String> variables, Set<String> functions,
                             Set<OperationType> operations, DataType returnType) {
    public ExpressionInfo {
        variables = Collections.unmodifiableSet(new LinkedHashSet<>(variables));
        functions = Collections.unmodifiableSet(new LinkedHashSet<>(functions));
        operations = Collections.unmodifiableSet(new LinkedHashSet<>(operations));
    }

    static ExpressionInfo of(Expression root) {
        Collector collector = new Collector();
        collector.walk(root, true);
        return new ExpressionInfo(collector.variables, collector.functions, collector.operations, typeOf(root));
    }

    private static final class Collector {
        private final Set<String> variables = new LinkedHashSet<>();
        private final Set<String> functions = new LinkedHashSet<>();
        private final Set<OperationType> operations = new LinkedHashSet<>();
        private final Set<String> visitedBodies = new HashSet<>();

        /** Visit every branch, including unused alternatives, without executing their contents. */
        private void walk(Expression node, boolean inputs) {
            if (node instanceof RuleProgram program) {
                walk(program.result(), inputs);
            } else if (node instanceof CompositeOperationExpression sequence) {
                sequence.getExpressions().forEach(item -> walk(item, inputs));
            } else if (node instanceof VariableExpression<?> variable) {
                if (inputs && !BindingOperation.LOCALS.equals(variable.getOperandType())) {
                    variables.add(variable.toString());
                }
            } else if (node instanceof FunctionExpression function) {
                functions.add(function.getName().toString());
                walk(function.getName(), inputs);
                function.getParameters().forEach(item -> walk(item, inputs));
            } else if (node instanceof OperationExpression operation) {
                operations.add(operation.getOperationType());
                if (operation instanceof BindingOperation) {
                    return;
                }
                walk(operation.getLeftOperand(), inputs);
                if (operation.getOperationType() != OperationType.PRIORITY_START) {
                    walk(operation.getRightOperand(), inputs);
                }
                if (operation instanceof RuleCall call) {
                    functions.add(call.definition().name());
                    if (visitedBodies.add(call.definition().name())) {
                        walk(call.definition().body(), false);
                    }
                }
                if (operation instanceof IterationOperationExpression iteration) {
                    walk(iteration.getReferenceContext(), inputs);
                }
                if (operation instanceof ConditionOperationExpression decision) {
                    walk(decision.getCondition(), inputs);
                    walk(decision.getThenOperand(), inputs);
                    walk(decision.getElseOperand(), inputs);
                } else if (operation instanceof ChainOperationExpression chain) {
                    chain.getRightListOperand().forEach(item -> walk(item, inputs));
                } else if (operation instanceof AggregationOperationExpression aggregate) {
                    aggregate.getRightListOperand().forEach(item -> walk(item, inputs));
                } else if (operation instanceof ListLiteralOperationExpression list) {
                    list.getRightListOperand().forEach(item -> walk(item, inputs));
                }
            }
        }
    }

    /** Use declared types and operation semantics only. Dynamic calls may have no known type. */
    static DataType typeOf(Expression node) {
        if (node instanceof RuleProgram program) return typeOf(program.result());
        if (node instanceof RuleCall call) return typeOf(call.definition().body());
        if (node instanceof CompositeOperationExpression sequence) {
            List<Expression> expressions = sequence.getExpressions();
            return expressions.isEmpty() ? UnknownType : typeOf(expressions.get(expressions.size() - 1));
        }
        if (node instanceof BooleanExpression) return BooleanType;
        if (node instanceof ListVariable list) return declared(list.getListType());
        if (node instanceof VariableExpression<?> variable) return declared(variable.getType());
        if (node instanceof ListLiteral list) return declared(list.getListType());
        if (node instanceof LiteralExpression<?> literal) return declared(literal.getType());
        if (node instanceof ListLiteralOperationExpression list) {
            for (Expression item : list.getRightListOperand()) {
                DataType element = typeOf(item);
                if (element != NullType) {
                    DataType result = DataTypeMapping.getDataTypeListDataType(element);
                    return result == element ? ListType : result;
                }
            }
            return ListType;
        }
        if (node instanceof FunctionExpression function && function.getBinding() != null) {
            return declared(function.getBinding().getReturnType());
        }
        if (node instanceof ConditionOperationExpression decision) {
            DataType yes = typeOf(decision.getThenOperand());
            DataType no = decision.getElseOperand() == null ? BooleanType : typeOf(decision.getElseOperand());
            return yes == no ? yes : UnknownType;
        }
        if (node instanceof TupleSelect select) {
            return select.getFields().size() == 1 ? listOf(select.getFields().values().iterator().next()) : TupleListType;
        }
        if (!(node instanceof OperationExpression operation)) return UnknownType;
        Expression input = operation.getLeftOperand();
        return switch (operation.getOperationType()) {
            case ASSIGN, SEPARATOR -> typeOf(operation.getRightOperand());
            case EQUAL, NOT_EQUAL, LESS, LESS_EQUAL, GREATER, GREATER_EQUAL, IN, NOT_IN, BETWEEN,
                    NOT, AND, OR, IMPLIES, MATCH, MATCHES, ALL_MATCH, ANY_MATCH, NONE_MATCH, CONTAINS,
                    CONTAINS_ALL, CONTAINS_ONLY, CONTAINS_EXACTLY, CONTAINS_NONE, CONTAINS_ANY,
                    STARTS_WITH, ENDS_WITH, IS_BLANK, IS_NULL, IS_EMPTY, NOT_EMPTY, HAS_ITEM, TO_Boolean -> BooleanType;
            case SIZE, LENGTH, COUNT, ITEM_POSITION, TO_INTEGER, GET_YEAR, WORD_COUNT -> IntegerType;
            case TO_STRING, TRIM, REPLACE, SUBSTRING, SUBSTRING_BEFORE, SUBSTRING_AFTER, APPEND, PREPEND,
                    TO_UPPER_CASE, TO_LOWER_CASE, TITLE_CASE, CAPITALIZE, REPEAT, PAD_LEFT, JOIN, SHORTEST, LONGEST -> StringType;
            case TO_DECIMAL, WEIGHTED_MEAN -> DecimalType;
            case DATE, TO_DAY, TO_DATE -> DateType;
            case DATE_TIME -> DateTimeType;
            case TO_PAIR -> PairType;
            case TO_TRIPLE -> TripleType;
            case TO_TUPLE -> TupleType;
            case PAIR_LIST -> PairListType;
            case TRIPLE_LIST -> TripleListType;
            case TUPLE_LIST, GROUP_BY -> TupleListType;
            case SPLIT -> StringListType;
            case FILTER, SORT, TAKE, SKIP, DISTINCT, DROP_NULLS, REVERSE -> listOf(typeOf(input));
            case SUM, MINIMUM, MAXIMUM, MEAN, MEDIAN, MODE, FIRST, LAST, FIND_FIRST, FIND_LAST, GET_ITEM ->
                    elementOf(typeOf(input));
            case BINDING, PRIORITY_START, FUNCTION, INVOKE, ADD, SUBTRACT, MUL, DIVIDE, POWER, MIN, MAX,
                    ABS, ROUND, ADD_YEARS, ADD_MONTHS, ADD_DAYS, SUB_YEARS, SUB_MONTHS, SUB_DAYS,
                    SET_YEAR, SET_MONTH, SET_DAY -> typeOf(input);
            case COALESCE -> {
                DataType first = typeOf(input);
                yield first == NullType && operation instanceof ChainOperationExpression chain
                        ? typeOf(chain.getRightListOperand().get(0)) : first;
            }
            default -> previewType(operation);
        };
    }

    /** Sibling preview operations may be merged independently of the inspection API. */
    private static DataType previewType(OperationExpression operation) {
        return switch (operation.getOperationType().name()) {
            case "RANGE" -> IntegerListType;
            case "COUNT_BY" -> TupleListType;
            case "MAX_BY", "MIN_BY" -> elementOf(typeOf(operation.getLeftOperand()));
            case "DISTINCT_BY" -> typeOf(operation.getLeftOperand());
            case "CASE" -> {
                List<Expression> branches = ((ChainOperationExpression) operation).getRightListOperand();
                DataType result = typeOf(branches.get(1));
                for (int i = 3; i < branches.size(); i += 2) {
                    if (typeOf(branches.get(i)) != result) yield UnknownType;
                }
                if (branches.size() % 2 == 1 && typeOf(branches.get(branches.size() - 1)) != result) {
                    yield UnknownType;
                }
                yield result;
            }
            default -> UnknownType;
        };
    }

    private static DataType declared(Class<?> type) {
        Type annotation = type == null ? null : type.getAnnotation(Type.class);
        return annotation == null ? UnknownType : annotation.dataType();
    }

    private static DataType listOf(DataType type) {
        if (type.name().endsWith("ListType")) return type;
        DataType list = DataTypeMapping.getDataTypeListDataType(type);
        return list == type ? ListType : list;
    }

    private static DataType elementOf(DataType type) {
        if (type == ListType) return UnknownType;
        return DataType.valueOf(type.name().replace("ListType", "Type"));
    }
}
