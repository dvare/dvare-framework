package org.dvare.test;

import java.util.List;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.rule.RuleBinding;
import org.dvare.config.RuleConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OrderWorkflowTest {
    private static final String ROUTE_ORDER = """
            IF code -> isBlank() or units <= 0 THEN 'Manual review'
            ELSE IF code -> trim() -> toUpperCase() -> startsWith('VIP-') and units >= 5
            THEN 'Priority'
            ELSE 'Standard'
            ENDIF
            """;

    private static final String SHIPPING_LABELS = """
            code -> map(let item:StringType -> trim() -> toUpperCase())
                 -> filter(let item:StringType -> startsWith('SHIP-'))
                 -> distinct() -> sort()
            """;

    private static final String REORDER_DECISION = """
            IF units -> filter(let qty:IntegerType > 0) -> sum() >= 10
            THEN 'Reorder'
            ELSE 'Stock sufficient'
            ENDIF
            """;

    private final RuleConfiguration rules = new RuleConfiguration();

    @Test
    void routesOrdersByCodeAndQuantityUsingTheSameCompiledRule() throws Exception {
        RuleBinding route = rules.compile(ROUTE_ORDER, Order.class);

        assertEquals("Priority", rules.getEvaluator().evaluate(route, new Order(" vip-101 ", 5)));
        assertEquals("Standard", rules.getEvaluator().evaluate(route, new Order("std-102", 3)));
        assertEquals("Standard", rules.getEvaluator().evaluate(route, new Order("vip-103", 4)));
        assertEquals("Manual review", rules.getEvaluator().evaluate(route, new Order(null, 2)));
        assertEquals("Manual review", rules.getEvaluator().evaluate(route, new Order("   ", 2)));
        assertEquals("Manual review", rules.getEvaluator().evaluate(route, new Order("VIP-103", 0)));
    }

    @Test
    void buildsSortedUniqueShippingLabelsAfterNormalizingCodes() throws Exception {
        RuleBinding labels = rules.compile(SHIPPING_LABELS, Order.class);

        assertEquals(List.of("SHIP-A", "SHIP-B"), evaluateBatch(labels, List.of(
                new Order(" ship-b ", 6), new Order("ship-a", 4),
                new Order("SHIP-B", 0), new Order(" hold-c ", -3))));
        assertEquals(List.of(), evaluateBatch(labels, List.of(new Order(" hold-c ", 3))));
        assertEquals(List.of("SHIP-C"), evaluateBatch(labels, List.of(new Order(" ship-c ", 1))));
    }

    @Test
    void reordersAtTheThresholdUsingOnlyPositiveQuantitiesAcrossBatches() throws Exception {
        RuleBinding reorder = rules.compile(REORDER_DECISION, Order.class);

        assertEquals("Reorder", evaluateBatch(reorder, List.of(
                new Order(" ship-b ", 6), new Order("ship-a", 4),
                new Order("SHIP-B", 0), new Order(" hold-c ", -3))));
        assertEquals("Stock sufficient", evaluateBatch(reorder, List.of(new Order("ship-a", 4))));
        assertEquals("Stock sufficient", evaluateBatch(reorder, List.of(new Order("return", -3))));
        assertEquals("Reorder", evaluateBatch(reorder, List.of(new Order("ship-c", 11))));
    }

    private Object evaluateBatch(RuleBinding rule, List<Order> orders) throws Exception {
        InstancesBinding data = new InstancesBinding();
        data.addInstance("self", orders);
        return rules.getEvaluator().evaluate(rule, data);
    }

    public static class Order {
        public final String code;
        public final int units;

        public Order(String code, int units) {
            this.code = code;
            this.units = units;
        }
    }
}
