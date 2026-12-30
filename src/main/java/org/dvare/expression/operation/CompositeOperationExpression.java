package org.dvare.expression.operation;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.expression.operation.utility.BindingOperation;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.Expression;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.literal.LiteralExpression;

import java.util.List;

/**
 * @author Muhammad Hammad
 * @since 2016-06-30
 */
public class CompositeOperationExpression extends Expression {

    private final List<Expression> expressions;

    private final boolean localScope;

    public CompositeOperationExpression(List<Expression> expressions) {
        this(expressions, false);
    }

    public CompositeOperationExpression(List<Expression> expressions, boolean localScope) {
        this.expressions = expressions;
        this.localScope = localScope;
    }

    /** Preserve evaluation-local variables when copying a parsed rule. */
    public boolean hasLocalScope() {
        return localScope;
    }

    @Override
    public LiteralExpression<?> interpret(InstancesBinding instancesBinding) throws InterpretException {

        if (!localScope) {
            return evaluate(instancesBinding);
        }
        Object previous = instancesBinding.getInstance(BindingOperation.LOCALS);
        instancesBinding.removeInstance(BindingOperation.LOCALS);
        try {
            return evaluate(instancesBinding);
        } finally {
            instancesBinding.removeInstance(BindingOperation.LOCALS);
            if (previous != null) {
                instancesBinding.addInstance(BindingOperation.LOCALS, previous);
            }
        }
    }

    /** Evaluate statements in order and return the final result. */
    private LiteralExpression<?> evaluate(InstancesBinding instancesBinding) throws InterpretException {
        LiteralExpression<?> result = null;
        for (Expression expression : expressions) {
            result = expression.interpret(instancesBinding);
        }
        return result;
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> v) {
        return v.visit(this);
    }

    public List<Expression> getExpressions() {
        return expressions;
    }

    @Override
    public String toString() {
        StringBuilder toStringBuilder = new StringBuilder();
        if (expressions != null) {
            for (Expression expression : expressions) {
                toStringBuilder.append(expression);
                toStringBuilder.append(" ");
            }
        }

        return toStringBuilder.toString();
    }
}
