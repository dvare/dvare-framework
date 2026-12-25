package org.dvare.test.logical;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.binding.rule.RuleBinding;
import org.dvare.config.RuleConfiguration;
import org.dvare.evaluator.RuleEvaluator;
import org.dvare.expression.BaseExpressionVisitor;
import org.dvare.expression.Expression;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BooleanParsingTest {
    private void assertResult(String rule, Object expected) throws Exception {
        RuleConfiguration factory = new RuleConfiguration();
        Expression expression = factory.getParser().fromString(rule, new ContextsBinding());
        RuleEvaluator evaluator = factory.getEvaluator();
        assertEquals(expected, evaluator.evaluate(new RuleBinding(expression), new InstancesBinding()));
        Expression copy = expression.accept(new BaseExpressionVisitor());
        assertEquals(expected, evaluator.evaluate(new RuleBinding(copy), new InstancesBinding()));
    }

    @Test
    void evaluatesGroupedFalseLiteral() throws Exception {
        assertResult("true and (false)", false);
    }

    @Test
    void evaluatesAndWithGroupedDisjunction() throws Exception {
        assertResult("true and (false or true)", true);
        assertResult("false and (false or true)", false);
    }

    @Test
    void selectsBranchWithNestedBooleanGroups() throws Exception {
        assertResult("if true and ((false) or true) then 1 else 2 endif", 1);
    }

    @Test
    void selectsBranchUsingBooleanLiteral() throws Exception {
        assertResult("if false then 1 else 2 endif", 2);
        assertResult("if true then 1 else 2 endif", 1);
    }
}
