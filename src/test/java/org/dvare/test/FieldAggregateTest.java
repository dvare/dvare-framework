package org.dvare.test;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.config.RuleConfiguration;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.BaseExpressionVisitor;
import org.dvare.expression.Expression;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FieldAggregateTest {
    private final RuleConfiguration rules = new RuleConfiguration();
    public record Order(String code, Integer units) {}
    private final Order order = new Order("A", 3);

    private final List<Order> rows = List.of(order, new Order("B", 1), new Order("A", 5));

    private Object batch(String rule) throws Exception {
        InstancesBinding data = new InstancesBinding();
        data.addInstance("self", rows);
        Expression parsed = rules.compile(rule, Order.class).getExpression();
        Object result = parsed.interpret(data).getValue();
        assertEquals(result, parsed.accept(new BaseExpressionVisitor()).interpret(data).getValue());
        assertEquals(result, rules.compile(parsed.toString(), Order.class).getExpression().interpret(data).getValue());
        return result;
    }

    @Test
    void aggregatesNamedFieldsAndPreservesRows() throws Exception {
        String list = "TupleList(code, units) -> ";
        assertEquals(9, batch(list + "sumBy(units)"));
        assertEquals(3, batch(list + "meanBy(units)"));
        assertEquals("B", batch(list + "minBy(units) -> get('code')"));
        assertEquals(5, batch(list + "maxBy(units) -> get('units')"));
        assertEquals(List.of(3, 1), batch(list + "distinctBy(code) -> select(units)"));
        assertEquals(List.of(2, 1), batch(list + "countBy(code) -> select(count)"));
        assertNull(batch(list + "filter(units > 10) -> maxBy(units)"));
        assertThrows(ExpressionParseException.class, () -> batch(list + "sumBy(unknown)"));
    }

    @Test
    void sharesOperationsAcrossPairAndTripleColumns() throws Exception {
        for (String list : List.of("Pair(code,units) -> ", "Triple(code,units,units) -> ")) {
            assertEquals(9, batch(list + "sumBy(right)"));
            assertEquals(3, batch(list + "meanBy(right)"));
            assertEquals("B", batch(list + "minBy(right) -> getLeft()"));
            assertEquals("A", batch(list + "maxBy(right) -> getLeft()"));
            assertEquals(List.of(3, 1), batch(list + "distinctBy(left) -> values()"));
            assertEquals(List.of("A", "B"), batch(list + "countBy(left) -> select(key)"));
        }
        assertEquals(9, batch("Triple(code,units,code) -> sumBy(middle)"));
        assertEquals(9, batch("Triple(code,units,code) -> sumBy(units)"));
        assertEquals(9, batch("Pair(code,units) -> sumBy(units)"));
        assertThrows(ExpressionParseException.class, () -> batch("Pair(units,units) -> sumBy(units)"));
    }
}
