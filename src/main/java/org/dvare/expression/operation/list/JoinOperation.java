package org.dvare.expression.operation.list;

import org.dvare.annotations.Operation;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.literal.NullLiteral;
import org.dvare.expression.literal.StringLiteral;
import org.dvare.expression.operation.ListOperationExpression;
import org.dvare.expression.operation.OperationType;

import java.util.List;
import java.util.Stack;
import java.util.StringJoiner;

@Operation(type = OperationType.JOIN)
public class JoinOperation extends ListOperationExpression {
    /** Join values in input order, e.g. ['A','B'] -> join(', '). */
    public JoinOperation() {
        super(OperationType.JOIN);
    }

    /** Accept an optional separator, e.g. join() or join('-'). */
    @Override
    public Integer parse(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts)
            throws ExpressionParseException {
        if (pos + 1 >= tokens.length || !"(".equals(tokens[pos + 1])) {
            throw new ExpressionParseException("Expected ( after join").atToken(pos + 1);
        }
        int end = super.parse(tokens, pos, stack, contexts);
        if (rightOperand.size() > 1) {
            throw new ExpressionParseException("Join accepts at most one separator").atToken(pos + 3);
        }
        return end;
    }

    /** Skip null entries and return an empty string for an empty list. */
    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        Object separator = rightOperand.isEmpty() ? "" : rightOperand.get(0).interpret(instances).getValue();
        if (!(separator instanceof String)) {
            throw new InterpretException("Join requires a string separator");
        }
        List<?> values = extractValues(instances, leftOperand);
        if (values == null) {
            return new NullLiteral<>();
        }
        StringJoiner result = new StringJoiner((String) separator);
        for (Object value : values) {
            if (value != null) {
                result.add(value.toString());
            }
        }
        return new StringLiteral(result.toString());
    }

    /** Dispatch a join to the expression visitor. */
    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
