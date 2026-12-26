package org.dvare.expression.operation.list;

import org.dvare.annotations.Operation;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.parser.ExpressionParser;
import org.dvare.util.Tuple;
import java.util.Stack;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.Expression;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.literal.BooleanLiteral;
import org.dvare.expression.literal.ListLiteral;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.literal.NullLiteral;
import org.dvare.expression.operation.*;
import org.dvare.util.Pair;
import org.dvare.util.Triple;

import java.util.ArrayList;
import java.util.List;

/**
 * @author Muhammad Hammad
 * @since 2016-06-30
 */
@Operation(type = OperationType.FILTER)
public class FilterOperation extends ListOperationExpression {

    private String tupleScope = "self";

    public FilterOperation() {
        super(OperationType.FILTER);
    }


    @Override
    public Integer findNextExpression(String[] tokens, int pos, Stack<Expression> stack,
                                      ContextsBinding contexts)
            throws ExpressionParseException {
        if (!TupleSchema.isList(leftOperand)) {
            return super.findNextExpression(tokens, pos, stack, contexts);
        }
        TupleArguments.Call call = TupleArguments.read(tokens, pos);
        if (call.arguments().size() != 1) {
            throw new ExpressionParseException("Expected one tuple filter predicate")
                    .atToken(pos);
        }
        int start = call.arguments().get(0).start();
        if ("let".equalsIgnoreCase(tokens[start])) {
            if (start + 3 >= call.end() || !tokens[start + 1].matches("[a-zA-Z_][a-zA-Z_0-9]*:TupleType")
                    || !"|".equals(tokens[start + 2])) {
                throw new ExpressionParseException("Expected let name:TupleType | predicate").atToken(start);
            }
            tupleScope = tokens[start + 1].split(":", 2)[0];
            start += 3;
        }
        ContextsBinding row = TupleSchema.rowTypes(TupleSchema.fields(leftOperand, contexts), tupleScope);
        rightOperand.add(new ExpressionParser(configurationRegistry).parseArgument(tokens, start, call.end(), row));
        return call.end();
    }

    public void copyScopeFrom(FilterOperation source) {
        tupleScope = source.tupleScope;
    }

    @Override
    public String toString() {
        if ("self".equals(tupleScope)) {
            return super.toString();
        }
        return leftOperand.toString().trim() + " -> filter(let " + tupleScope + ":TupleType | "
                + rightOperand.get(0).toString().trim() + ")";
    }

    @Override
    public LiteralExpression<?> interpret(InstancesBinding instancesBinding) throws InterpretException {

        List<?> values = extractValues(instancesBinding, leftOperand);

        if (values != null) {

            List<?> includedValues = values;
            if (rightOperand.size() == 1) {
                Expression includeParam = rightOperand.get(0);
                if (TupleSchema.isList(leftOperand)) {
                    List<Tuple> matching = new ArrayList<>();
                    for (Object value : values) {
                        Tuple tuple = (Tuple) value;
                        LiteralExpression<?> result = includeParam.interpret(TupleSchema.rowData(tuple, tupleScope));
                        if (Boolean.TRUE.equals(result.getValue())) {
                            matching.add(tuple);
                        } else if (result.getValue() != null && !(result.getValue() instanceof Boolean)) {
                            throw new InterpretException("Tuple filter requires a boolean predicate");
                        }
                    }
                    includedValues = matching;
                } else if (includeParam instanceof BooleanLiteral) {
                    if (!((BooleanLiteral) includeParam).getValue()) {
                        includedValues = new ArrayList<>();
                    }
                } else if (isPairList(values) || isTripleList(values)) {
                    includedValues = toupleFilter(instancesBinding, includeParam, values);
                } else {
                    includedValues = includedFilter(includeParam, instancesBinding, values);
                }


            }
            return new ListLiteral(includedValues, dataTypeExpression);

        }
        return new NullLiteral<>();
    }


    private List<?> toupleFilter(InstancesBinding instancesBinding,
                                 Expression includeParam, List<?> values) throws InterpretException {
        List includedValues = new ArrayList<>();
        if (includeParam instanceof LogicalOperationExpression) {


            OperationExpression operationExpression = (OperationExpression) includeParam;

            Expression left = operationExpression.getLeftOperand();
            Expression right = operationExpression.getRightOperand();


            for (Object value : values) {
                if (value instanceof Pair) {
                    Pair<?, ?> valuePair = (Pair<?, ?>) value;
                    boolean result = solveLogical(operationExpression, instancesBinding, valuePair);
                    if (result) {
                        includedValues.add(valuePair);
                    }
                    operationExpression.setLeftOperand(left);
                    operationExpression.setRightOperand(right);
                } else if (value instanceof Triple) {
                    Triple<?, ?, ?> triplePair = (Triple<?, ?, ?>) value;
                    boolean result = solveLogical(operationExpression, instancesBinding, triplePair);
                    if (result) {
                        includedValues.add(triplePair);
                    }
                    operationExpression.setLeftOperand(left);
                    operationExpression.setRightOperand(right);
                }

            }


        } else if (includeParam instanceof RelationalOperationExpression || includeParam instanceof ChainOperationExpression) {

            for (Object value : values) {
                if (value instanceof Pair) {
                    Pair<?, ?> valuePair = (Pair<?, ?>) value;
                    Boolean result = buildEqualityOperationExpression(includeParam,
                            instancesBinding, valuePair);
                    if (result) {
                        includedValues.add(valuePair);
                    }
                } else if (value instanceof Triple) {
                    Triple<?, ?, ?> triplePair = (Triple<?, ?, ?>) value;
                    Boolean result = buildEqualityOperationExpression(includeParam,
                            instancesBinding, triplePair);
                    if (result) {
                        includedValues.add(triplePair);
                    }
                }
            }
        }
        return includedValues;
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> v) {
        return v.visit(this);
    }
}