package org.dvare.expression.operation;


import org.dvare.binding.model.ContextsBinding;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.dvare.expression.operation.flow.ELSE;
import org.dvare.expression.operation.flow.ENDIF;
import org.dvare.expression.operation.flow.THEN;
import org.dvare.expression.operation.utility.ExpressionSeparator;
import org.dvare.expression.operation.utility.RightPriority;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Stack;

/**
 * @author Muhammad Hammad
 * @since 2016-06-30
 */
public abstract class LogicalOperationExpression extends OperationExpression {
    protected static Logger logger = LoggerFactory.getLogger(LogicalOperationExpression.class);

    public LogicalOperationExpression(OperationType operationType) {
        super(operationType);
    }

    @Override
    public Integer parse(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts) throws ExpressionParseException {
        Expression left = stack.pop();

        pos = findNextExpression(tokens, pos + 1, stack, contexts);

        Expression right = stack.pop();

        this.leftOperand = left;
        this.rightOperand = right;
        if (logger.isDebugEnabled()) {
            logger.debug("OperationExpression Call Expression : {}", getClass().getSimpleName());
        }
        stack.push(this);

        return pos;
    }


    @Override
    public Integer findNextExpression(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts) throws ExpressionParseException {
        int start = pos;
        boolean hasOperand = false;
        for (; pos < tokens.length; pos++) {
            String token = tokens[pos];
            OperationExpression next = configurationRegistry.getOperation(token);
            if (next instanceof RightPriority || next instanceof THEN || next instanceof ELSE
                    || next instanceof ENDIF || next instanceof ExpressionSeparator
                    || next instanceof ListLiteralOperationENDExpression) {
                break;
            }
            if (next instanceof LogicalOperationExpression && next.getOperationType() != OperationType.NOT
                    && next.getOperationType().precedence() <= operationType.precedence()) {
                break;
            }
            if (next == null) {
                if (hasOperand) {
                    throw new ExpressionParseException("Unexpected token " + token).atToken(pos);
                }
                stack.push(buildExpression(token, contexts, pos, tokens));
            } else {
                pos = next.parseAt(tokens, pos, stack, contexts);
            }
            hasOperand = true;
        }
        if (!hasOperand) {
            throw new ExpressionParseException("Expected a boolean operand").atToken(start);
        }
        return pos - 1;
    }

}
