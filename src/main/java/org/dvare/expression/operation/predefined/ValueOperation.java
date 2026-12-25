package org.dvare.expression.operation.predefined;

import org.dvare.binding.model.ContextsBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.dvare.expression.operation.ChainOperationExpression;
import org.dvare.expression.operation.OperationType;

import java.util.Stack;

abstract class ValueOperation extends ChainOperationExpression {
    private final int argumentCount;

    ValueOperation(OperationType type, int argumentCount) {
        super(type);
        this.argumentCount = argumentCount;
    }

    @Override
    public Integer parse(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts)
            throws ExpressionParseException {
        if (pos + 1 >= tokens.length || !"(".equals(tokens[pos + 1])) {
            throw new ExpressionParseException("Expected (").atToken(pos + 1);
        }
        int end = super.parse(tokens, pos, stack, contexts);
        if (rightOperand.size() != argumentCount) {
            throw new ExpressionParseException(tokens[pos] + " expects " + argumentCount + " arguments").atToken(end);
        }
        return end;
    }

    protected String text(Object value) throws InterpretException {
        if (!(value instanceof String)) {
            throw new InterpretException(getSymbols().get(0) + " requires a string");
        }
        return (String) value;
    }
}
