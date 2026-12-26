package org.dvare.expression.operation.list;

import org.dvare.annotations.Operation;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.literal.LiteralType;
import org.dvare.expression.literal.NullLiteral;
import org.dvare.expression.literal.StringLiteral;
import org.dvare.expression.operation.ChainOperationExpression;
import org.dvare.expression.operation.OperationType;
import org.dvare.util.DataTypeMapping;
import org.dvare.util.Tuple;

import java.util.Stack;

@Operation(type = OperationType.TUPLE_GET)
public class TupleGet extends ChainOperationExpression {
    public TupleGet() {
        super(OperationType.TUPLE_GET);
    }

    @Override
    public Integer parse(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts)
            throws ExpressionParseException {
        int end = super.parse(tokens, pos, stack, contexts);
        if (rightOperand.size() != 1 || !(rightOperand.get(0) instanceof StringLiteral field)) {
            throw new ExpressionParseException("get expects one quoted tuple field").atToken(pos + 2);
        }
        TupleSchema.checkField(TupleSchema.fields(leftOperand, contexts), field.getValue(), pos + 2);
        return end;
    }

    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        Object source = interpretOperand(leftOperand, instances).getValue();
        if (source == null) {
            return new NullLiteral<>();
        }
        if (!(source instanceof Tuple tuple)) {
            throw new InterpretException("get requires a tuple row");
        }
        String name = ((StringLiteral) rightOperand.get(0)).getValue();
        if (!tuple.fields().containsKey(name)) {
            throw new InterpretException("Unknown tuple field: " + name);
        }
        Object value = tuple.get(name);
        if (value == null) {
            return new NullLiteral<>();
        }
        try {
            return LiteralType.getLiteralExpression(value, DataTypeMapping.getTypeMapping(value.getClass()));
        } catch (org.dvare.exceptions.parser.IllegalValueException error) {
            throw new InterpretException("Cannot read tuple field " + name, error);
        }
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
