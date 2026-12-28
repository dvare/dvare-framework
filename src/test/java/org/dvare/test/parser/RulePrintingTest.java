package org.dvare.test.parser;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.binding.rule.RuleBinding;
import org.dvare.config.RuleConfiguration;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.BaseExpressionVisitor;
import org.dvare.expression.Expression;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RulePrintingTest {
    public record Order(Integer units, Integer size) {}
    public record Customer(Integer units, String tier) {}

    private final RuleConfiguration configuration = new RuleConfiguration();

    @Test
    void removesSelfFromSimpleFieldsInTheOnlyContext() throws Exception {
        RuleBinding original = configuration.compile("(1 + 2) * self.units", Order.class);
        String printed = original.getExpression().toString();
        assertEquals("(1 + 2) * units", printed);
        assertEquals(printed, original.getExpression().accept(new BaseExpressionVisitor()).toString());

        RuleBinding reparsed = configuration.compile(printed, Order.class);
        assertEquals(9, configuration.getEvaluator().evaluate(reparsed, new Order(3, 7)));
    }

    @Test
    void qualifiesAFieldWhenItsNameIsAnOperation() throws Exception {
        RuleBinding original = configuration.compile("self.size", Order.class);
        String printed = original.getExpression().toString();
        assertEquals("self.size", printed);
        assertEquals(7, configuration.evaluate(printed, new Order(3, 7)));
    }

    @Test
    void validatesAndEvaluatesIndependentNamedContexts() throws Exception {
        checkContextRoundTrip("order");
    }

    @Test
    void keepsSelfQualifiedAlongsideAnotherContext() throws Exception {
        checkContextRoundTrip("self");
    }

    @Test
    void validatesAnOrderBatchAgainstACustomerThreshold() throws Exception {
        ContextsBinding contexts = contexts("order");
        String rule = "allMatch(order, row | row.units > c.units)";
        Expression expression = configuration.getParser().fromString(rule, contexts);
        assertEquals(rule, expression.toString());
        RuleBinding reparsed = new RuleBinding(configuration.getParser().fromString(expression.toString(), contexts));

        InstancesBinding data = new InstancesBinding();
        data.addInstance("order", List.of(new Order(3, 7), new Order(5, 7)));
        data.addInstance("c", new Customer(2, "gold"));
        assertEquals(true, configuration.getEvaluator().evaluate(reparsed, data));
        data.addInstance("c", new Customer(4, "gold"));
        assertEquals(false, configuration.getEvaluator().evaluate(reparsed, data));
    }

    @Test
    void rejectsIncompatibleTypesAcrossContexts() {
        String rule = "order.units > c.tier";
        assertThrows(ExpressionParseException.class,
                () -> configuration.getParser().fromString(rule, contexts("order")));
    }

    @Test
    void reportsTheInvalidContextOrFieldAtItsSourcePosition() {
        ContextsBinding contexts = contexts("order");
        for (String invalid : new String[]{"customer.units", "c.quantity"}) {
            String rule = "order.units > " + invalid;
            ExpressionParseException error = assertThrows(ExpressionParseException.class,
                    () -> configuration.getParser().fromString(rule, contexts));
            assertEquals(rule.indexOf(invalid), error.getPosition());
        }
    }

    /** Distinguish the order's units from the customer's units after printing the rule. */
    private void checkContextRoundTrip(String orderName) throws Exception {
        ContextsBinding contexts = contexts(orderName);
        String rule = orderName + ".units > c.units and c.tier = 'gold'";
        Expression expression = configuration.getParser().fromString(rule, contexts);
        assertEquals(rule, expression.toString());

        RuleBinding reparsed = new RuleBinding(configuration.getParser().fromString(expression.toString(), contexts));
        InstancesBinding data = new InstancesBinding();
        data.addInstance(orderName, new Order(3, 7));
        data.addInstance("c", new Customer(2, "gold"));
        assertEquals(true, configuration.getEvaluator().evaluate(new RuleBinding(expression), data));
        assertEquals(true, configuration.getEvaluator().evaluate(reparsed, data));

        data.addInstance("c", new Customer(4, "gold"));
        assertEquals(false, configuration.getEvaluator().evaluate(reparsed, data));
        data.addInstance("c", new Customer(2, "silver"));
        assertEquals(false, configuration.getEvaluator().evaluate(reparsed, data));
    }

    /** Bind order or self and c to separate model types with overlapping field names. */
    private ContextsBinding contexts(String orderName) {
        ContextsBinding contexts = new ContextsBinding();
        contexts.addContext(orderName, Order.class);
        contexts.addContext("c", Customer.class);
        return contexts;
    }
}
