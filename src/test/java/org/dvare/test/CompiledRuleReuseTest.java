package org.dvare.test;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.rule.RuleBinding;
import org.dvare.config.RuleConfiguration;
import org.dvare.evaluator.RuleEvaluator;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CompiledRuleReuseTest {
    public record Order(String code, Integer units) {}

    private final RuleConfiguration configuration = new RuleConfiguration();
    private final RuleEvaluator evaluator = configuration.getEvaluator();

    @Test
    void reusesConditionalRuleAcrossRecordsAndMissingValues() throws Exception {
        RuleBinding rule = configuration.compile("IF units = 3 THEN code ELSE 'other' ENDIF", Order.class);

        assertEquals("A", evaluator.evaluate(rule, new Order("A", 3)));
        assertEquals("other", evaluator.evaluate(rule, new Order("B", null)));
        assertEquals("other", evaluator.evaluate(rule, new Order("C", 1)));
        assertEquals("D", evaluator.evaluate(rule, new Order("D", 3)));
    }

    @Test
    void reusesMatchingAndCollectionRulesAcrossBatches() throws Exception {
        RuleBinding matches = configuration.compile("containsExactly(code, ['A','B'])", Order.class);
        RuleBinding collect = configuration.compile("collect(row | row.units * 2)", Order.class);
        List<Order> first = List.of(new Order("A", 3), new Order("B", 1));
        List<Order> second = List.of(new Order("B", 4));

        assertEquals(true, evaluateBatch(matches, first));
        assertEquals(false, evaluateBatch(matches, second));
        assertEquals(false, evaluateBatch(matches, List.of()));
        assertEquals(true, evaluateBatch(matches, first));

        assertEquals(List.of(6, 2), evaluateBatch(collect, first));
        assertEquals(List.of(), evaluateBatch(collect, List.of()));
        assertEquals(List.of(8), evaluateBatch(collect, second));
        assertEquals(List.of(6, 2), evaluateBatch(collect, first));
    }

    /** Run the already compiled rule against a fresh batch binding. */
    private Object evaluateBatch(RuleBinding rule, List<Order> orders) throws Exception {
        InstancesBinding data = new InstancesBinding();
        data.addInstance("self", orders);
        return evaluator.evaluate(rule, data);
    }
}
