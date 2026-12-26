package org.dvare.test;

import java.util.List;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.rule.RuleBinding;
import org.dvare.config.RuleConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OrderWorkflowTest {
    private static final String ROUTE_ORDER = """
            IF code -> isBlank() or units <= 0
                or code -> trim() -> toUpperCase() -> endsWith('-HOLD') THEN 'Manual review'
            ELSE IF code -> trim() -> toUpperCase() -> startsWith('VIP-') and units >= 5
            THEN 'Priority'
            ELSE 'Standard'
            ENDIF
            """;

    private static final String DISPATCH_ORDER = """
            IF code -> trim() -> toUpperCase() -> startsWith('VIP-') THEN
                IF units between [5,9] THEN 'Express dispatch'
                ELSE IF units >= 10 THEN 'Bulk dispatch'
                ELSE 'Scheduled dispatch'
                ENDIF
            ELSE 'Standard dispatch'
            ENDIF
            """;

    private static final String ASSIGN_REVIEW_STATUS = """
            IF 1 = b
            THEN
                IF c = 1 THEN status := 'approved'
                ELSE status := 'review'
                ENDIF
            ENDIF
            """;

    private static final String ASSIGN_REVIEW_STATUS_WITH_FALLBACK = """
            IF 1 = b
            THEN
                IF c = 1 THEN status := 'approved'
                ELSE status := 'review'
                ENDIF
            ELSE status := 'skipped'
            ENDIF
            """;

    private static final String SHIPPING_LABELS = """
            code -> map(let item:StringType -> trim() -> toUpperCase() -> replace(' ', '-'))
                 -> filter(let item:StringType -> startsWith('SHIP-'))
                 -> distinct() -> sort()
            """;

    private static final String MANIFEST_FIRST_LABEL = """
            IF labels -> isEmpty() THEN 'No labels'
            ELSE (labels -> first() -> prepend('First label: '))
            ENDIF
            """;

    private static final String MANIFEST_COUNT = "labels -> size() -> toString() -> prepend('Label count: ') -> append('.')";

    private static final String REORDER_DECISION = """
            IF units -> filter(let qty:IntegerType > 0) -> sum() >= 10
            THEN 'Reorder'
            ELSE 'Stock sufficient'
            ENDIF
            """;

    private final RuleConfiguration rules = new RuleConfiguration();
    private final RuleBinding route = rules.compile(ROUTE_ORDER, Order.class);
    private final RuleBinding dispatch = rules.compile(DISPATCH_ORDER, Order.class);
    private final RuleBinding labels = rules.compile(SHIPPING_LABELS, Order.class);
    private final RuleBinding reorder = rules.compile(REORDER_DECISION, Order.class);

    private final RuleBinding firstLabel = rules.compile(MANIFEST_FIRST_LABEL, Manifest.class);
    private final RuleBinding labelCount = rules.compile(MANIFEST_COUNT, Manifest.class);

    OrderWorkflowTest() throws Exception {
    }

    @Test
    void processesPeakDemandWithPriorityDispatchAndStockReorder() throws Exception {
        RuleBinding review = rules.compile(ASSIGN_REVIEW_STATUS, Review.class);
        assertReviewStatus(review, new Review(1, 1), "approved");
        assertReviewStatus(review, new Review(0, 1), "pending");

        assertOrder(new Order(" vip-101 ", 5), "Priority", "Express dispatch");
        assertOrder(new Order("vip-103", 4), "Standard", "Scheduled dispatch");
        assertOrder(new Order("vip-104", 10), "Priority", "Bulk dispatch");
        assertOrder(new Order("std-102", 5), "Standard", "Standard dispatch");
        assertEquals("Manual review", rules.getEvaluator().evaluate(route, new Order(null, 2)));
        assertEquals("Manual review", rules.getEvaluator().evaluate(route, new Order(" vip-105-hold ", 5)));

        assertBatch(List.of(new Order(" ship b ", 6), new Order("ship-a", 4),
                new Order("SHIP-B", 0), new Order(" hold-c ", -3)),
                List.of("SHIP-A", "SHIP-B"), "Reorder", "First label: SHIP-A", "Label count: 2.");
        assertBatch(List.of(new Order(" hold-c ", 3)), List.of(), "Stock sufficient", "No labels", "Label count: 0.");
    }

    @Test
    void processesLightDemandWithScheduledDispatchAndSufficientStock() throws Exception {
        RuleBinding review = rules.compile(ASSIGN_REVIEW_STATUS, Review.class);
        assertReviewStatus(review, new Review(1, 0), "review");
        assertReviewStatus(review, new Review(0, 0), "pending");

        assertOrder(new Order(" vip-101 ", 4), "Standard", "Scheduled dispatch");
        assertOrder(new Order(" vip-101 ", 5), "Priority", "Express dispatch");
        assertOrder(new Order("vip-104", 10), "Priority", "Bulk dispatch");
        assertOrder(new Order("std-102", 4), "Standard", "Standard dispatch");
        assertEquals("Manual review", rules.getEvaluator().evaluate(route, new Order("   ", 2)));
        assertEquals("Manual review", rules.getEvaluator().evaluate(route, new Order("VIP-103", 0)));
        assertEquals("Manual review", rules.getEvaluator().evaluate(route, new Order("VIP-103-HOLD", 2)));

        assertBatch(List.of(new Order(" ship c ", 4), new Order("SHIP-C", 0),
                new Order("hold-a", -3)), List.of("SHIP-C"), "Stock sufficient", "First label: SHIP-C", "Label count: 1.");
        assertBatch(List.of(new Order("return", -3)), List.of(), "Stock sufficient", "No labels", "Label count: 0.");
        assertBatch(List.of(new Order("ship-c", 11)), List.of("SHIP-C"), "Reorder", "First label: SHIP-C", "Label count: 1.");
    }

    @Test
    void skipsIneligibleReviewsAndKeepsTheirStatusSeparateFromShippingDecisions() throws Exception {
        RuleBinding review = rules.compile(ASSIGN_REVIEW_STATUS_WITH_FALLBACK, Review.class);

        assertReviewStatus(review, new Review(1, 1), "approved");
        assertReviewStatus(review, new Review(0, 1), "skipped");
        assertReviewStatus(review, new Review(1, 0), "review");
        assertReviewStatus(review, new Review(0, 0), "skipped");

        assertOrder(new Order(" vip-202 ", 6), "Priority", "Express dispatch");
        assertOrder(new Order("std-205", 2), "Standard", "Standard dispatch");
        assertEquals("Manual review", rules.getEvaluator().evaluate(route, new Order("VIP-206-HOLD", 6)));
        assertBatch(List.of(new Order(" hold d ", 2), new Order("ship-e", 2), new Order(" SHIP E ", 3)),
                List.of("SHIP-E"), "Stock sufficient", "First label: SHIP-E", "Label count: 1.");
    }

    private void assertReviewStatus(RuleBinding rule, Review review, String expectedStatus) throws Exception {
        rules.getEvaluator().aggregate(rule, review);
        assertEquals(expectedStatus, review.status);
    }

    private void assertOrder(Order order, String expectedRoute, String expectedDispatch) throws Exception {
        assertEquals(expectedRoute, rules.getEvaluator().evaluate(route, order));
        assertEquals(expectedDispatch, rules.getEvaluator().evaluate(dispatch, order));
    }

    private void assertBatch(List<Order> orders, List<String> expectedLabels, String expectedReorder,
                             String expectedFirstLabel, String expectedLabelCount)
            throws Exception {
        Object actualLabels = evaluateBatch(labels, orders);
        assertEquals(expectedLabels, actualLabels);
        List<String> labelValues = ((List<?>) actualLabels).stream().map(String.class::cast).toList();
        Manifest manifest = new Manifest(labelValues);
        assertEquals(expectedFirstLabel, rules.getEvaluator().evaluate(firstLabel, manifest));
        assertEquals(expectedLabelCount, rules.getEvaluator().evaluate(labelCount, manifest));
        assertEquals(expectedReorder, evaluateBatch(reorder, orders));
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

    public static class Manifest {
        public final String[] labels;

        public Manifest(List<String> labels) {
            this.labels = labels.toArray(String[]::new);
        }
    }

    public static class Review {
        public final int b;
        public final int c;
        public String status = "pending";

        public Review(int b, int c) {
            this.b = b;
            this.c = c;
        }
    }
}
