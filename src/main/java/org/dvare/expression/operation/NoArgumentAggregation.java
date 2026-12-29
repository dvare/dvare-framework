package org.dvare.expression.operation;

import org.dvare.binding.model.ContextsBinding;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;

import java.util.Stack;

/** Parse an aggregation call with empty parentheses, such as sum(). */
public abstract class NoArgumentAggregation extends AggregationOperationExpression {
    protected NoArgumentAggregation(OperationType type) {
        super(type);
    }

    @Override
    public Integer findNextExpression(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts)
            throws ExpressionParseException {
        if (pos >= tokens.length || !"(".equals(tokens[pos])) {
            throw new ExpressionParseException("Expected (").atToken(pos);
        }
        if (pos + 1 >= tokens.length || !")".equals(tokens[pos + 1])) {
            throw new ExpressionParseException(getSymbols().get(0) + " takes no arguments").atToken(pos + 1);
        }
        return pos + 1;
    }
}
