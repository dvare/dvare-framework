package org.dvare.expression.operation.utility;

import org.dvare.annotations.Operation;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.config.ConfigurationRegistry;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.operation.LogicalOperationExpression;
import org.dvare.expression.operation.OperationExpression;
import org.dvare.expression.operation.OperationType;

import java.util.Stack;

/**
 * @author Muhammad Hammad
 * @since 2016-06-30
 */
@Operation(type = OperationType.PRIORITY_START)
public class LeftPriority extends OperationExpression {
    public LeftPriority() {
        super(OperationType.PRIORITY_START);
    }


    @Override
    public Integer parse(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts) throws ExpressionParseException {

        Stack<Expression> group = new Stack<>();
        pos = findNextExpression(tokens, pos + 1, group, contexts);
        this.rightOperand = group.pop();
        this.leftOperand = group.pop();
        stack.push(this);
        return pos;
    }

    @Override
    public Integer findNextExpression(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts) throws ExpressionParseException {
        int start = pos;
        for (; pos < tokens.length; pos++) {
            OperationExpression op = ConfigurationRegistry.INSTANCE.getOperation(tokens[pos]);
            if (op == null && pos > start) {
                throw new ExpressionParseException("Unexpected token " + tokens[pos]).atToken(pos);
            }
            if (op instanceof RightPriority || op instanceof LogicalOperationExpression) {
                checkSingleNonOperationExpression(tokens, start, pos, stack, contexts);
            }
            if (op instanceof RightPriority) {
                if (stack.isEmpty()) {
                    throw new ExpressionParseException("Empty parentheses").atToken(pos);
                }
                stack.push(op);
                return pos;
            }
            if (op != null) {
                pos = op.parseAt(tokens, pos, stack, contexts);
            }
        }
        throw new ExpressionParseException("Missing closing parenthesis");
    }

    @Override
    public LiteralExpression<?> interpret(InstancesBinding instancesBinding) throws InterpretException {
        return interpretOperand(leftOperand, instancesBinding);
    }

    @Override
    public String toString() {
        StringBuilder toStringBuilder = new StringBuilder();

        // left parenthesis
        toStringBuilder.append(operationType.getTokens().get(0));
        toStringBuilder.append(" ");

        // parenthesis content
        if (leftOperand != null) {
            toStringBuilder.append(leftOperand.toString());
            toStringBuilder.append(" ");
        }

        // right parenthesis
        if (rightOperand != null) {
            toStringBuilder.append(rightOperand.toString());
            toStringBuilder.append(" ");
        }

        return toStringBuilder.toString();
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> v) {
        return v.visit(this);
    }
}