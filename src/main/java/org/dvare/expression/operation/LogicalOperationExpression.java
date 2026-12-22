package org.dvare.expression.operation;


import org.dvare.binding.model.ContextsBinding;
import org.dvare.config.ConfigurationRegistry;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.dvare.expression.operation.flow.ELSE;
import org.dvare.expression.operation.flow.ENDIF;
import org.dvare.expression.operation.flow.THEN;
import org.dvare.expression.operation.utility.EndForAll;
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
        int oldPos = pos;
        ConfigurationRegistry configurationRegistry = ConfigurationRegistry.INSTANCE;
        for (; pos < tokens.length; pos++) {
            String token = tokens[pos];

            OperationExpression op = configurationRegistry.getOperation(token);
            if (op == null && pos > oldPos) {
                throw new ExpressionParseException("Unexpected token " + token).atToken(pos);
            }
            if (op != null) {

                // A single literal before another binary operator completes this operand.
                boolean nextBinary = op instanceof LogicalOperationExpression
                        && op.getOperationType() != OperationType.NOT && pos == oldPos + 1;
                if (nextBinary || op instanceof RightPriority || op instanceof EndForAll
                        || op instanceof THEN || op instanceof ELSE || op instanceof ENDIF) {
                    checkSingleNonOperationExpression(tokens, oldPos, pos, stack, contexts);
                    return pos - 1;
                }

                pos = op.parseAt(tokens, pos, stack, contexts);

                if (pos + 1 < tokens.length) {
                    OperationExpression testOp = configurationRegistry.getOperation(tokens[pos + 1]);
                    if (testOp instanceof LogicalOperationExpression) {
                        return pos;
                    }
                }
            }
        }

        // reached end of the tokens and only one token was left that was not an OperationExpression
        checkSingleNonOperationExpression(tokens, oldPos, pos, stack, contexts);

        return pos;
    }

}
