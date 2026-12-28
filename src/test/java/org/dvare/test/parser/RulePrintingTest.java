package org.dvare.test.parser;

import org.dvare.binding.rule.RuleBinding;
import org.dvare.config.RuleConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RulePrintingTest {
    public record Order(Integer units) {}

    @Test
    void printsArithmeticSymbolsAndReparsesTheSameGrouping() throws Exception {
        RuleConfiguration configuration = new RuleConfiguration();
        RuleBinding original = configuration.compile("(1 + 2) * units", Order.class);
        String printed = original.getExpression().toString();
        assertEquals("(1 + 2) * self.units", printed);

        RuleBinding reparsed = configuration.compile(printed, Order.class);
        assertEquals(9, configuration.getEvaluator().evaluate(reparsed, new Order(3)));
    }
}
