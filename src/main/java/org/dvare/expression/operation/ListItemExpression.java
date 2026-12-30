package org.dvare.expression.operation;

import org.dvare.binding.data.DataRow;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.Expression;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.operation.utility.BindingOperation;
import org.dvare.expression.veriable.VariableExpression;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Set;

/** Evaluates an expression such as {@code let p:PairType -> getValue()} in a private item scope. */
public final class ListItemExpression {
    private final Expression expression;
    private final InstancesBinding local;
    private final Set<Binding> bindings = new LinkedHashSet<>();

    private record Binding(String context, String name) {}

    public ListItemExpression(Expression expression, InstancesBinding outer) {
        this(expression, outer, null);
    }

    public ListItemExpression(Expression expression, InstancesBinding outer, String itemName) {
        this.expression = expression;
        local = new InstancesBinding(new HashMap<>(outer.getInstances()));
        if (itemName != null) {
            bindings.add(new Binding("tmp", itemName));
        }
        collectBindings(expression);
        if (bindings.isEmpty()) {
            Expression source = expression;
            while (source instanceof OperationExpression operation) {
                source = operation.getLeftOperand();
            }
            if (source instanceof VariableExpression<?> variable) {
                bind(variable);
            }
        }
        for (Binding binding : bindings) {
            Object original = outer.getInstance(binding.context());
            local.addInstance(binding.context(), original instanceof DataRow row ? new DataRow(row) : new DataRow());
        }
    }

    /** Collect all item declarations in a compound predicate before evaluating it. */
    private void collectBindings(Expression node) {
        if (node instanceof BindingOperation let) {
            bind(let.getVariableExpression());
        } else if (node instanceof OperationExpression operation) {
            collectBindings(operation.getLeftOperand());
            collectBindings(operation.getRightOperand());
            if (operation instanceof ChainOperationExpression chain) {
                chain.getRightListOperand().forEach(this::collectBindings);
            } else if (operation instanceof AggregationOperationExpression aggregation) {
                aggregation.getRightListOperand().forEach(this::collectBindings);
            }
        }
    }

    private void bind(VariableExpression<?> variable) {
        bindings.add(new Binding(variable.getOperandType(), variable.getName()));
    }

    public LiteralExpression<?> evaluate(Object item) throws InterpretException {
        for (Binding binding : bindings) {
            local.addInstanceItem(binding.context(), binding.name(), item);
        }
        return expression.interpret(local);
    }

    public boolean matches(Object item) throws InterpretException {
        return isMatch(evaluate(item));
    }

    public static boolean isMatch(LiteralExpression<?> result) throws InterpretException {
        Object value = result.getValue();
        if (value != null && !(value instanceof Boolean)) {
            throw new InterpretException("List predicate must return a boolean");
        }
        return Boolean.TRUE.equals(value);
    }
}
