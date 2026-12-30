package org.dvare.expression.operation.list;

import org.dvare.annotations.Operation;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.literal.ListLiteral;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.literal.NullLiteral;
import org.dvare.expression.operation.ListOperationExpression;
import org.dvare.expression.operation.OperationType;

import java.util.List;
import java.util.Stack;
import java.util.stream.Collectors;

@Operation(type = OperationType.DROP_NULLS)
public class DropNulls extends ListOperationExpression {

    public DropNulls() {
        super(OperationType.DROP_NULLS);
    }

    @Override
    public Integer findNextExpression(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts)
            throws ExpressionParseException {
        if (pos + 1 >= tokens.length || !"(".equals(tokens[pos]) || !")".equals(tokens[pos + 1])) {
            throw new ExpressionParseException("dropNulls expects ()").atToken(pos);
        }
        return pos + 1;
    }

    @Override
    public LiteralExpression<?> interpret(InstancesBinding instancesBinding) throws InterpretException {
        List<?> values = extractValues(instancesBinding, leftOperand);

        if (values != null) {
            List<?> present = values
                    .stream()
                    .filter(java.util.Objects::nonNull)
                    .collect(Collectors.toList());
            return new ListLiteral(present, dataTypeExpression);
        }

        return new NullLiteral<>();
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> v) {
        return v.visit(this);
    }
}
