package org.dvare.expression.operation.list;

import org.dvare.annotations.Operation;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.datatype.DataType;
import org.dvare.expression.literal.*;
import org.dvare.expression.operation.OperationExpression;
import org.dvare.expression.operation.OperationType;
import org.dvare.expression.operation.utility.LeftPriority;
import org.dvare.expression.operation.utility.RightPriority;
import org.dvare.parser.ExpressionParser;
import org.dvare.util.TrimString;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Stack;
import java.util.StringJoiner;

/**
 * @author Muhammad Hammad
 * @since 2016-06-30
 */
@Operation(type = OperationType.MATCH)
public class Match extends OperationExpression {
    private static final Logger logger = LoggerFactory.getLogger(Match.class);

    protected List<Expression> leftOperand;

    public Match() {
        super(OperationType.MATCH);
    }

    public Match(OperationType operationType) {
        super(operationType);
    }


    @Override
    public Integer parse(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contextss) throws ExpressionParseException {

        if (pos + 1 >= tokens.length || !"(".equals(tokens[pos + 1])) {
            throw new ExpressionParseException("Expected ( after match").atToken(pos + 1);
        }
        pos = findNextExpression(tokens, pos + 1, stack, contextss);

        computeParam(leftOperand);
        stack.push(this);
        return pos;
    }


    private void computeParam(List<Expression> expressions) throws ExpressionParseException {


        if (expressions == null || expressions.size() < 2 || expressions.size() > 4) {
            throw new ExpressionParseException("match expects two values and up to two boolean flags");
        }
        for (int index = 2; index < expressions.size(); index++) {
            if (!(expressions.get(index) instanceof BooleanLiteral)) {
                throw new ExpressionParseException("match flags must be boolean literals");
            }
        }

        if (logger.isDebugEnabled()) {
            logger.debug("OperationExpression Call Expression : {}", getClass().getSimpleName());
        }
    }


    @Override
    public Integer findNextExpression(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts) throws ExpressionParseException {

        Stack<Expression> localStack = new Stack<>();
        for (; pos < tokens.length; pos++) {
            String token = tokens[pos];

            OperationExpression op = configurationRegistry.getOperation(token);
            if (op != null) {
                if (op instanceof RightPriority) {
                    this.leftOperand = new ArrayList<>(localStack);
                    return pos;
                } else if (!(op instanceof LeftPriority)) {
                    pos = op.parseAt(tokens, pos, localStack, contexts);
                }
            } else {

                localStack.add(buildExpression(token, contexts, pos, tokens));

            }
        }
        throw new ExpressionParseException("Expected )").atToken(tokens.length);
    }


    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        boolean only = flag(2);
        boolean all = leftOperand.size() == 2 || flag(3);
        return interpretMembership(instances, only, all);
    }

    private boolean flag(int index) {
        return leftOperand.size() > index && leftOperand.get(index) instanceof BooleanLiteral flag
                && Boolean.TRUE.equals(flag.getValue());
    }

    /** Evaluate both membership arguments with the current instance bindings. */
    protected LiteralExpression<?> interpretMembership(InstancesBinding instances, boolean only, boolean all)
            throws InterpretException {
        List<?> values = buildValues(instances, leftOperand.get(0));
        List<?> parameters = buildMatchParams(instances, leftOperand.get(1));
        return match(null, values, parameters, only, all);
    }

    /** Parse a two-argument membership call such as containsAll(code, ['A']). */
    protected int parseMembership(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts)
            throws ExpressionParseException {
        if (pos + 1 >= tokens.length || !"(".equals(tokens[pos + 1])) {
            throw new ExpressionParseException("Expected ( after " + getSymbols().get(0)).atToken(pos + 1);
        }
        int end = findNextExpression(tokens, pos + 1, stack, contexts);
        if (leftOperand == null || leftOperand.size() != 2) {
            throw new ExpressionParseException(getSymbols().get(0) + " requires two arguments").atToken(end);
        }
        stack.push(this);
        return end;
    }

    /** Parse two separate expressions, as in containsAny(code, ['A']). */
    protected int parseOverlap(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts)
            throws ExpressionParseException {
        TupleArguments.Call call = TupleArguments.read(tokens, pos + 1);
        if (call.arguments().size() != 2) {
            throw new ExpressionParseException(getSymbols().get(0) + " requires two arguments").atToken(call.end());
        }
        ExpressionParser parser = new ExpressionParser(configurationRegistry);
        leftOperand = new ArrayList<>();
        for (TupleArguments.Argument argument : call.arguments()) {
            leftOperand.add(parser.parseArgument(tokens, argument.start(), argument.end(), contexts));
        }
        stack.push(this);
        return call.end();
    }

    /** Check whether any normalized input value appears among the expected values. */
    protected LiteralExpression<?> interpretOverlap(InstancesBinding instances, boolean expectedOverlap)
            throws InterpretException {
        List<?> values = buildValues(instances, leftOperand.get(0));
        List<?> parameters = buildMatchParams(instances, leftOperand.get(1));
        if (values == null) {
            return new BooleanLiteral(false);
        }
        Set<Object> actual = distinctValues(values);
        boolean overlaps = distinctValues(parameters).stream().anyMatch(actual::contains);
        return new BooleanLiteral(overlaps == expectedOverlap);
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> v) {
        return v.visit(this);
    }


    protected List<?> buildValues(InstancesBinding instancesBinding, Expression valueParam) throws InterpretException {

        OperationExpression operationExpression = new ValuesOperation();
        operationExpression.setLeftOperand(valueParam);

        Object interpret = operationExpression.interpret(instancesBinding);

        return interpret instanceof ListLiteral list ? list.getValue() : null;
    }


    protected List<?> buildMatchParams(InstancesBinding instances, Expression parameter) throws InterpretException {
        LiteralExpression<?> result = parameter.interpret(instances);
        if (result instanceof ListLiteral list) {
            return list.getValue();
        }
        return result instanceof NullLiteral ? List.of() : List.of(result.getValue());
    }

    /** Check allowed and required values independently. Repeated values count once. */
    protected LiteralExpression<?> match(DataType type, List<?> values, List<?> parameters,
                                         Boolean inside, Boolean exists) throws InterpretException {
        if (values == null || parameters == null) {
            return new BooleanLiteral(false);
        }
        if (values.isEmpty() && parameters.isEmpty()) {
            return new BooleanLiteral(true);
        }
        Set<Object> actual = distinctValues(values);
        Set<Object> expected = distinctValues(parameters);
        boolean matches = (inside || exists)
                && (!inside || expected.containsAll(actual))
                && (!exists || actual.containsAll(expected));
        return new BooleanLiteral(matches);
    }

    private Set<Object> distinctValues(List<?> values) {
        Set<Object> result = new HashSet<>();
        for (Object value : values) {
            result.add(value instanceof String text ? TrimString.trim(text) : value);
        }
        return result;
    }

    @Override
    public String toString() {
        StringJoiner arguments = new StringJoiner(", ", getSymbols().get(0) + "(", ")");
        for (Expression argument : leftOperand) {
            arguments.add(argument.toString());
        }
        return arguments.toString();
    }

    public List<Expression> getLeftListOperand() {
        return leftOperand;
    }

    public void setLeftListOperand(List<Expression> leftOperand) {
        this.leftOperand = leftOperand;
    }
}
