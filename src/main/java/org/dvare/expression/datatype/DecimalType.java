package org.dvare.expression.datatype;

import org.dvare.annotations.Type;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.literal.BooleanLiteral;
import org.dvare.expression.literal.DecimalLiteral;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.operation.OperationExpression;

import java.math.BigDecimal;
import java.math.MathContext;

@Type(dataType = DataType.DecimalType)
public class DecimalType extends DataTypeExpression {
    public DecimalType() {
        super(DataType.DecimalType);
    }

    @Override
    public LiteralExpression<?> evaluate(OperationExpression operation, LiteralExpression<?> left,
                                         LiteralExpression<?> right) throws InterpretException {
        if (!(left.getValue() instanceof BigDecimal) || !(right.getValue() instanceof BigDecimal)) {
            throw new InterpretException("Use toDecimal() for both operands");
        }
        BigDecimal a = (BigDecimal) left.getValue();
        BigDecimal b = (BigDecimal) right.getValue();
        switch (operation.getOperationType()) {
            case ADD:
                return new DecimalLiteral(a.add(b));
            case SUBTRACT:
                return new DecimalLiteral(a.subtract(b));
            case MUL:
                return new DecimalLiteral(a.multiply(b));
            case DIVIDE:
                if (b.signum() == 0) {
                    throw new InterpretException("Division by zero");
                }
                return new DecimalLiteral(a.divide(b, MathContext.DECIMAL128));
            case EQUAL:
                return new BooleanLiteral(a.compareTo(b) == 0);
            case NOT_EQUAL:
                return new BooleanLiteral(a.compareTo(b) != 0);
            case LESS:
                return new BooleanLiteral(a.compareTo(b) < 0);
            case LESS_EQUAL:
                return new BooleanLiteral(a.compareTo(b) <= 0);
            case GREATER:
                return new BooleanLiteral(a.compareTo(b) > 0);
            case GREATER_EQUAL:
                return new BooleanLiteral(a.compareTo(b) >= 0);
            default:
                throw new InterpretException("Unsupported decimal operation " + operation.getOperationType());
        }
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
