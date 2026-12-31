package org.dvare.expression.operation.predefined;

import org.dvare.annotations.Operation;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.datatype.DataType;
import org.dvare.expression.datatype.StringType;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.literal.LiteralType;
import org.dvare.expression.literal.NullLiteral;
import org.dvare.expression.operation.ChainOperationExpression;
import org.dvare.expression.operation.OperationType;
import org.dvare.util.TrimString;

/**
 * @author Muhammad Hammad
 * @since 2016-06-30
 */
@Operation(type = OperationType.APPEND, dataTypes = {DataType.StringType})
public class Append extends ChainOperationExpression {
    public Append() {
        super(OperationType.APPEND);
    }


    @Override
    public LiteralExpression<?> interpret(InstancesBinding instancesBinding) throws InterpretException {
        Object source = interpretOperand(leftOperand, instancesBinding).getValue();
        if (source == null) {
            return new NullLiteral<>();
        }
        Object argument = interpretOperand(rightOperand.get(0), instancesBinding).getValue();
        if (argument == null) {
            return new NullLiteral<>();
        }

        String value = TrimString.trim(source.toString());
        String suffix = TrimString.trim(argument.toString());
        return LiteralType.getLiteralExpression(value.concat(suffix), StringType.class);
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> v) {
        return v.visit(this);
    }

}