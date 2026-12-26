package org.dvare.expression.operation.list;

import org.dvare.annotations.Operation;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.literal.TupleLiteral;
import org.dvare.expression.operation.OperationType;

@Operation(type = OperationType.TO_TUPLE)
public class ToTuple extends TupleListOperation {
    public ToTuple() {
        super(OperationType.TO_TUPLE);
    }

    @Override
    public TupleLiteral interpret(InstancesBinding instances) throws InterpretException {
        return new TupleLiteral(buildTuple(instances));
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
