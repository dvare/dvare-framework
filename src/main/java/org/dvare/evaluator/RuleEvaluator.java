package org.dvare.evaluator;


import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.rule.RuleBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.Expression;
import org.dvare.expression.literal.LiteralExpression;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;

/**
 * @author Muhammad Hammad
 * @since 2016-06-30
 */
public class RuleEvaluator {
    static Logger logger = LoggerFactory.getLogger(RuleEvaluator.class);


    public Object evaluate(RuleBinding rule, Object object) throws InterpretException {
        InstancesBinding instancesBinding = new InstancesBinding(new HashMap<>());
        instancesBinding.addInstance("self", object);
        return evaluate(rule, instancesBinding);
    }

    public Object evaluate(RuleBinding rule, InstancesBinding instancesBinding) throws InterpretException {

        return interpret(rule, instancesBinding).getValue();
    }

    /** Serialize access to the same expression because variable nodes hold temporary row values. */
    private LiteralExpression<?> interpret(RuleBinding rule, InstancesBinding instances) throws InterpretException {
        Expression expression = rule.getExpression();
        synchronized (expression) {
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
