package org.dvare.test.utility;

import org.dvare.binding.data.DataRow;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.rule.RuleBinding;
import org.dvare.config.RuleConfiguration;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.BaseExpressionVisitor;
import org.junit.jupiter.api.Test;

import org.dvare.debug.DebugEvent;
import org.dvare.debug.DebugOptions;
import org.dvare.expression.datatype.DataType;
import org.dvare.binding.function.FunctionBinding;
import org.dvare.expression.datatype.IntegerType;
import java.util.List;
import java.util.ArrayList;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RuleDebugTest {
    public record Order(Integer units, String code) {}
    private final RuleConfiguration rules = new RuleConfiguration();
    private final Order order = new Order(3, "A12");

    @Test
    void printsTheEntireGroupedExpressionAndRoundTrips() throws Exception {
        RuleBinding rule = rules.compile("print((units + 1) * 2)", Order.class);
        InstancesBinding result = rules.getEvaluator().aggregate(rule, order);
        assertEquals(8, ((DataRow) result.getInstance("log")).get("(units + 1) * 2"));
        assertEquals("print((units + 1) * 2)", rule.getExpression().toString());
        assertEquals(8, rules.evaluate(rule.getExpression().toString(), order));
    }

    @Test
    void rejectsMissingAndAmbiguousArguments() {
        for (String rule : List.of("print()", "print(1, 2)", "print('a', 1, 2)", "print(1,)", "print(,1)")) {
            assertThrows(ExpressionParseException.class, () -> rules.compile(rule, Order.class), rule);
        }
    }

    @Test
    void keepsLabelsAcrossAliasesAndVisitorCopies() throws Exception {
        for (String alias : List.of("print", "Print", "log", "Log", "debug")) {
            RuleBinding rule = rules.compile(alias + "('Total', units * 2)", Order.class);
            RuleBinding copy = new RuleBinding(rule.getExpression().accept(new BaseExpressionVisitor()));
            InstancesBinding result = rules.getEvaluator().aggregate(copy, order);
            assertEquals(6, ((DataRow) result.getInstance("log")).get("Total"));
            assertEquals(6, rules.evaluate(copy.getExpression().toString(), order));
        }
    }

    @Test
    void tracesAListPipelineAndKeepsTheOriginalResult() throws Exception {
        String source = "[10,20,30,40,50] -> debug('Original') -> filter(x > 20) "
                + "-> debug('Filtered') -> sum() -> debug('Total')";
        List<DebugEvent> events = new ArrayList<>();
        rules.setDebugListener(events::add);
        RuleBinding rule = rules.compile(source, Order.class);
        assertEquals(120, rules.getEvaluator().evaluate(rule, order));
        assertEquals(List.of("Original", "Filtered", "Total"), events.stream().map(DebugEvent::label).toList());
        assertEquals(List.of(10, 20, 30, 40, 50), events.get(0).value());
        assertEquals(List.of(30, 40, 50), events.get(1).value());
        assertEquals(DataType.IntegerListType, events.get(1).type());
        assertEquals(120, events.get(2).value());
        assertEquals(source.lastIndexOf("debug"), events.get(2).position());
        assertEquals(120, rules.evaluate(rule.getExpression().toString(), order));
    }

    @Test
    void retainsRepeatedEventsAndResetsHistoryBetweenEvaluations() throws Exception {
        rules.setDebugOptions(DebugOptions.ENABLED);
        String source = "  def x := units; print(x); x := 4; print(x)";
        RuleBinding rule = rules.compile(source, Order.class);
        InstancesBinding data = new InstancesBinding();
        data.addInstance("self", order);
        assertEquals(4, rules.getEvaluator().evaluate(rule, data));
        List<DebugEvent> first = data.getDebugEvents();
        assertEquals(List.of(3, 4), first.stream().map(DebugEvent::value).toList());
        assertEquals(source.indexOf("print"), first.get(0).position());
        assertEquals(source.lastIndexOf("print"), first.get(1).position());
        assertEquals(4, ((DataRow) data.getInstance("log")).get("x"));
        assertThrows(UnsupportedOperationException.class, first::clear);
        data.addInstance("self", new Order(8, "B"));
        rules.getEvaluator().evaluate(rule, data);
        assertEquals(List.of(8, 4), data.getDebugEvents().stream().map(DebugEvent::value).toList());
        assertEquals(3, first.get(0).value());
    }

    @Test
    void observesFunctionsAndExecutedBranchesOnly() throws Exception {
        rules.setDebugOptions(DebugOptions.ENABLED);
        String source = "FUNCTION twice(n:IntegerType) print('inside', n * 2) ENDFUNCTION "
                + "IF units > 1 THEN print('outside', twice(units)) ELSE print(0) ENDIF";
        InstancesBinding data = rules.getEvaluator().aggregate(rules.compile(source, Order.class), order);
        assertEquals(List.of("inside", "outside"), data.getDebugEvents().stream().map(DebugEvent::label).toList());
        assertEquals(source.indexOf("print"), data.getDebugEvents().get(0).position());
        assertEquals(6, ((DataRow) data.getInstance("log")).get("inside"));
        assertNull(data.getInstance("n"));
    }

    @Test
    void masksAndLimitsEveryDiagnosticDestinationWithoutChangingValues() throws Exception {
        List<DebugEvent> seen = new ArrayList<>();
        rules.setDebugListener(seen::add);
        rules.setDebugOptions(new DebugOptions(true, true, Set.of("Secret"), 2, 2, 12));
        String source = "print('Secret', code); print('Items', [1,2,3]); print('End', units)";
        RuleBinding rule = rules.compile(source, Order.class);
        InstancesBinding data = rules.getEvaluator().aggregate(rule, order);
        assertEquals(2, seen.size());
        assertEquals(data.getDebugEvents(), seen);
        assertEquals("***", seen.get(0).value());
        assertEquals("***", seen.get(0).expression());
        assertEquals("***", ((DataRow) data.getInstance("log")).get("Secret"));
        assertEquals(List.of(1, 2, "…"), seen.get(1).value());
        assertEquals("A12", rules.evaluate("print('Secret', code)", order));
        assertEquals(6, rules.evaluate("[1,2,3] -> debug('Items') -> sum()", order));
    }

    @Test
    void preservesNullAndBooleanValuesAndSupportsDisablingAllDiagnostics() throws Exception {
        rules.setDebugOptions(DebugOptions.ENABLED);
        InstancesBinding data = rules.getEvaluator().aggregate(rules.compile("print(null)", Order.class), order);
        assertNull(data.getDebugEvents().get(0).value());
        assertEquals(DataType.NullType, data.getDebugEvents().get(0).type());
        rules.setDebugListener(event -> fail("Listener must be disabled"));
        rules.setDebugOptions(DebugOptions.DISABLED);
        assertEquals(true, rules.getEvaluator().evaluate(rules.compile("print(units > 2)", Order.class), data));
        assertTrue(data.getDebugEvents().isEmpty());
        assertNull(data.getInstance("log"));
    }

    @Test
    void supportsBareFieldsInBranchesAndAfterStatements() throws Exception {
        rules.setDebugOptions(DebugOptions.ENABLED);
        assertEquals(3, rules.evaluate("IF units > 0 THEN units -> debug('count') ELSE 0 ENDIF", order));
        assertEquals(3, rules.evaluate("print(0); units -> debug()", order));
        assertEquals(6, rules.evaluate("def n := print(units); n * 2", order));
    }

    @Test
    void reportsEachPredicateAndNestedPositionInOrder() throws Exception {
        rules.setDebugOptions(DebugOptions.ENABLED);
        String source = "  [1,2,3] -> filter(print('keep', x > 1)) -> debug('matching')";
        InstancesBinding data = rules.getEvaluator().aggregate(rules.compile(source, Order.class), order);
        List<DebugEvent> history = data.getDebugEvents();
        assertEquals(List.of(false, true, true, List.of(2, 3)), history.stream().map(DebugEvent::value).toList());
        assertEquals(source.indexOf("print"), history.get(0).position());
        assertEquals(source.indexOf("debug"), history.get(3).position());
        assertThrows(UnsupportedOperationException.class, () -> ((List<?>) history.get(3).value()).clear());
    }

    @Test
    void sharesTheTraceWithRegisteredFunctionsAndKeepsDeclaredPositions() throws Exception {
        String declaration = "FUNCTION twice(n:IntegerType) print('double', n * 2) ENDFUNCTION";
        rules.registerFunction(declaration);
        List<DebugEvent> seen = new ArrayList<>();
        rules.setDebugListener(seen::add);
        assertEquals(6, rules.evaluate("twice(units)", order));
        assertEquals(declaration.indexOf("print"), seen.get(0).position());
        assertEquals(DataType.IntegerType, seen.get(0).type());
    }

    public static class Counter {
        private int calls;

        /** Detect an accidentally repeated evaluation. */
        public Integer nextValue() {
            return ++calls;
        }
    }

    @Test
    void evaluatesOnceEvenWhenDisabledOrTheListenerThrows() throws Exception {
        Counter counter = new Counter();
        rules.registerFunction(new FunctionBinding("nextValue", counter, IntegerType.class));
        rules.setDebugListener(event -> { throw new IllegalStateException("broken listener"); });
        RuleBinding rule = rules.compile("print(nextValue())", Order.class);
        assertEquals(1, rules.getEvaluator().evaluate(rule, order));
        rules.setDebugOptions(DebugOptions.DISABLED);
        assertEquals(2, rules.getEvaluator().evaluate(rule, order));
        assertEquals(2, counter.calls);
    }

    @Test
    void boundsLongTextAndAllowsHistoryWithoutALogContext() throws Exception {
        rules.setDebugOptions(new DebugOptions(false, false, Set.of(), 3, 2, 4));
        RuleBinding rule = rules.compile("print('Name',code)", Order.class);
        Order input = new Order(3, "long text");
        InstancesBinding data = rules.getEvaluator().aggregate(rule, input);
        assertNull(data.getInstance("log"));
        assertEquals("lon…", data.getDebugEvents().get(0).value());
        assertEquals("long text", rules.getEvaluator().evaluate(rule, input));
        assertThrows(IllegalArgumentException.class, () -> new DebugOptions(true, false, Set.of(), -1, 0, 0));
    }

    @Test
    void preservesTupleFieldsAndObservesBatchColumns() throws Exception {
        rules.setDebugOptions(DebugOptions.ENABLED);
        List<Order> orders = List.of(order, new Order(5, "B"));
        RuleBinding select = rules.compile("TupleList(code, units) -> debug('rows') -> select(units)", Order.class);
        assertEquals(List.of(3, 5), rules.getEvaluator().evaluate(select, orders));
        RuleBinding sum = rules.compile("units -> debug('column') -> sum()", Order.class);
        InstancesBinding data = rules.getEvaluator().aggregate(sum, orders);
        assertEquals(List.of(3, 5), data.getDebugEvents().get(0).value());
        assertEquals(8, rules.getEvaluator().evaluate(sum, orders));
    }
}
