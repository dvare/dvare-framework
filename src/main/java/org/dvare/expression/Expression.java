package org.dvare.expression;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.datatype.DataType;
import org.dvare.expression.operation.OperationType;
import java.util.Set;
import org.dvare.expression.literal.BooleanLiteral;
import org.dvare.expression.literal.LiteralExpression;

/**
 * @author Muhammad Hammad
 * @since 2016-06-30
 */
public abstract class Expression {

    public LiteralExpression<?> interpret(InstancesBinding instancesBinding) throws InterpretException {
        return new BooleanLiteral(false);
    }

    /** Inspect the parsed tree without evaluating the rule or invoking user code. */
    public ExpressionInfo inspect() {
        return ExpressionInfo.of(this);
    }

    /** Referenced variables using the same names as the printed expression. */
    public Set<String> getVariables() {
        return inspect().variables();
    }

    /** Java and rule functions called by this expression. */
    public Set<String> getFunctions() {
        return inspect().functions();
    }

    /** Unique operations in tree traversal order. */
    public Set<OperationType> getOperations() {
        return inspect().operations();
    }

    /** Static result type, or UnknownType when it depends on runtime values. */
    public DataType getReturnType() {
        return ExpressionInfo.typeOf(this);
    }

    public abstract <T> T accept(ExpressionVisitor<T> v);
}



