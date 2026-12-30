package org.dvare.expression.operation.flow;

import org.dvare.annotations.Operation;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.literal.BooleanLiteral;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.operation.ConditionOperationExpression;
import org.dvare.expression.operation.LogicalOperationExpression;
import org.dvare.expression.operation.OperationExpression;
import org.dvare.expression.operation.OperationType;

import java.util.List;
import java.util.Stack;

@Operation(type = OperationType.IF)
public class IF extends ConditionOperationExpression {

    public IF() {
        super(OperationType.IF);
    }


    @Override
    public Integer parse(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts) throws ExpressionParseException {
        pos = findNextExpression(tokens, pos + 1, stack, contexts);
        stack.push(this);
        return pos;
    }


    @Override
    public Integer findNextExpression(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts) throws ExpressionParseException {
        int start = pos;
        for (; pos < tokens.length; pos++) {
            OperationExpression operation = configurationRegistry.getOperation(tokens[pos]);
            if (operation == null) {
                continue;
            }
            if (operation instanceof THEN || operation instanceof LogicalOperationExpression) {
                checkSingleNonOperationExpression(tokens, start, pos, stack, contexts);
            }
            if (operation instanceof THEN) {
                if (stack.isEmpty()) {
                    throw new ExpressionParseException("Missing IF condition");
                }
                this.condition = stack.pop();
                pos = operation.parseAt(tokens, pos, stack, contexts);
                this.thenOperand = stack.pop();
            } else if (operation instanceof ELSE) {
                pos = operation.parseAt(tokens, pos, stack, contexts);
                this.elseOperand = stack.pop();
                if (elseOperand instanceof ConditionOperationExpression) {
                    return pos;
                }
            } else if (operation instanceof ENDIF) {
                return pos;
            } else {
                pos = operation.parseAt(tokens, pos, stack, contexts);
            }
        }
        return pos;
    }

    @Override
    public LiteralExpression<?> interpret(InstancesBinding instancesBinding) throws InterpretException {

        Expression fallback = elseOperand == null ? new BooleanLiteral(false) : elseOperand;
        return BranchEvaluator.evaluate(instancesBinding, List.of(condition, thenOperand), this::toBoolean, fallback);
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> v) {
        return v.visit(this);
    }

}