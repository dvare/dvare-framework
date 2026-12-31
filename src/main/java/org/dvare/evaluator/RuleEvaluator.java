package org.dvare.evaluator;


import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.rule.RuleBinding;
import org.dvare.debug.DebugEvent;
import org.dvare.debug.DebugOptions;

import java.util.function.Consumer;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.Expression;
import org.dvare.expression.literal.LiteralExpression;

import java.util.HashMap;

/**
 * @author Muhammad Hammad
 * @since 2016-06-30
 */
public class RuleEvaluator {
    private final DebugOptions debugOptions;
    private final Consumer<DebugEvent> listener;

    /** Preserve legacy log capture for evaluators constructed directly. */
    public RuleEvaluator() {
        this(DebugOptions.LEGACY, null);
    }

    /** Snapshot the configured policy. Each evaluation receives independent history. */
    public RuleEvaluator(DebugOptions debugOptions, Consumer<DebugEvent> listener) {
        this.debugOptions = java.util.Objects.requireNonNull(debugOptions);
        this.listener = listener;
    }


    public Object evaluate(RuleBinding rule, Object object) throws InterpretException {
        InstancesBinding instancesBinding = new InstancesBinding(new HashMap<>());
        instancesBinding.addInstance("self", object);
        return evaluate(rule, instancesBinding);
    }

    public Object evaluate(RuleBinding rule, InstancesBinding instancesBinding) throws InterpretException {

        return interpret(rule, instancesBinding).getValue();
    }

    private LiteralExpression<?> interpret(RuleBinding rule, InstancesBinding instances) throws InterpretException {
        Expression expression = rule.getExpression();
        synchronized (expression) {
            if (instances == null) {
                instances = new InstancesBinding();
            }
            instances.beginEvaluation(debugOptions, listener);
            return expression.interpret(instances);
        }
    }

    public InstancesBinding aggregate(RuleBinding rule, Object object) throws InterpretException {
        InstancesBinding instancesBinding = new InstancesBinding(new HashMap<>());
        instancesBinding.addInstance("self", object);

        return aggregate(rule, instancesBinding);
    }


    public InstancesBinding aggregate(RuleBinding rule, InstancesBinding instancesBinding) throws InterpretException {

        interpret(rule, instancesBinding);
        return instancesBinding;
    }
}
