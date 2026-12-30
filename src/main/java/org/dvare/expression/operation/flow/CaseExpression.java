package org.dvare.expression.operation.flow;

import org.dvare.annotations.Operation;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.literal.NullLiteral;
import org.dvare.expression.operation.ChainOperationExpression;
import org.dvare.expression.operation.ListItemExpression;
import org.dvare.expression.operation.OperationType;
import org.dvare.parser.ExpressionParser;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import java.util.Stack;

@Operation(type = OperationType.CASE)
public class CaseExpression extends ChainOperationExpression {
    public CaseExpression() {
        super(OperationType.CASE);
    }

    /** Parse CASE [value] WHEN test THEN result ... [ELSE fallback] ENDCASE. */
    @Override
    public Integer parse(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts)
            throws ExpressionParseException {
        // Relational operators pass the first argument position on their right side.
        if (pos > 0 && !"CASE".equals(tokens[pos]) && "CASE".equals(tokens[pos - 1])) {
            pos--;
        }
        ExpressionParser parser = new ExpressionParser(configurationRegistry);
        int cursor = delimiter(tokens, pos + 1);
        if (!"WHEN".equals(tokens[cursor])) {
            throw new ExpressionParseException("Expected WHEN").atToken(cursor);
        }
        if (cursor > pos + 1) {
            leftOperand = parser.parseArgument(tokens, pos + 1, cursor, contexts);
        }
        while ("WHEN".equals(tokens[cursor])) {
            int then = delimiter(tokens, cursor + 1);
            if (!"THEN".equalsIgnoreCase(tokens[then])) {
                throw new ExpressionParseException("Expected THEN").atToken(then);
            }
            rightOperand.add(parser.parseArgument(tokens, cursor + 1, then, contexts));
            cursor = delimiter(tokens, then + 1);
            rightOperand.add(parser.parseArgument(tokens, then + 1, cursor, contexts));
        }
        if ("ELSE".equalsIgnoreCase(tokens[cursor])) {
            int end = delimiter(tokens, cursor + 1);
            rightOperand.add(parser.parseArgument(tokens, cursor + 1, end, contexts));
            cursor = end;
        }
        if (!OperationType.closesCase(tokens[cursor])) {
            throw new ExpressionParseException("Expected ENDCASE").atToken(cursor);
        }
        stack.push(this);
        return cursor;
    }

    /** Find the next branch boundary outside nested CASE and IF expressions. */
    private int delimiter(String[] tokens, int start) throws ExpressionParseException {
        Deque<OperationType> nested = new ArrayDeque<>();
        for (int i = start; i < tokens.length; i++) {
            String token = tokens[i];
            if (nested.isEmpty() && ("WHEN".equals(token) || "THEN".equalsIgnoreCase(token)
                    || "ELSE".equalsIgnoreCase(token) || OperationType.closesCase(token))) {
                return i;
            }
            if ("CASE".equals(token)) {
                nested.push(OperationType.CASE);
            } else if ("IF".equalsIgnoreCase(token)) {
                boolean elseIf = nested.peek() == OperationType.IF && "ELSE".equalsIgnoreCase(tokens[i - 1]);
                if (!elseIf) {
                    nested.push(OperationType.IF);
                }
            } else if (OperationType.closesCase(token) || "ENDIF".equalsIgnoreCase(token)) {
                nested.pop();
            }
        }
        throw new ExpressionParseException("Expected ENDCASE").atToken(tokens.length);
    }

    /** Evaluate the optional selector once and only the selected result. */
    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        Expression fallback = rightOperand.size() % 2 == 0
                ? new NullLiteral<>() : rightOperand.get(rightOperand.size() - 1);
        if (leftOperand == null) {
            return BranchEvaluator.evaluate(instances, rightOperand, ListItemExpression::isMatch, fallback);
        }
        Object selector = leftOperand.interpret(instances).getValue();
        return BranchEvaluator.evaluate(instances, rightOperand,
                test -> Objects.equals(selector, test.getValue()), fallback);
    }

    @Override
    public String toString() {
        StringBuilder text = new StringBuilder("CASE");
        if (leftOperand != null) {
            text.append(" ").append(leftOperand);
        }
        int i = 0;
        for (; i + 1 < rightOperand.size(); i += 2) {
            text.append(" WHEN ").append(rightOperand.get(i)).append(" THEN ").append(rightOperand.get(i + 1));
        }
        if (i < rightOperand.size()) {
            text.append(" ELSE ").append(rightOperand.get(i));
        }
        return text.append(" ENDCASE").toString();
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
