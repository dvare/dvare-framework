package org.dvare.expression.operation.list;

import org.dvare.annotations.Operation;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.operation.OperationType;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.literal.ListLiteral;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.literal.NullLiteral;
import org.dvare.expression.operation.ListOperationExpression;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import java.util.Stack;

import java.util.ArrayList;
import java.util.List;

@Operation(type = OperationType.FLATTEN)
public class Flatten extends ListOperationExpression {
    public Flatten() {
        super(OperationType.FLATTEN);
    }

    @Override
    public Integer findNextExpression(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts)
            throws ExpressionParseException {
        if (pos + 1 >= tokens.length || !"(".equals(tokens[pos]) || !")".equals(tokens[pos + 1])) {
            throw new ExpressionParseException(getSymbols().get(0) + " expects ()").atToken(pos);
        }
        return pos + 1;
    }

    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        List<?> values = extractValues(instances, leftOperand);
        if (values == null) {
            return new NullLiteral<>();
        }
        List<Object> result = new ArrayList<>();
        for (Object value : values) {
            if (value instanceof List<?> nested) {
                result.addAll(nested);
            } else {
                result.add(value);
            }
        }
        return new ListLiteral(result, dataTypeExpression);
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
