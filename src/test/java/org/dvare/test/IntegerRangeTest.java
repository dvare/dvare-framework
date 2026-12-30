package org.dvare.test;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.config.RuleConfiguration;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.BaseExpressionVisitor;
import org.dvare.expression.Expression;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class IntegerRangeTest {
    private final RuleConfiguration rules = new RuleConfiguration();
    public record Order(String code, Integer units) {}
    private final Order order = new Order("A", 3);

    private Object run(String rule) throws Exception {
        Expression expression = rules.compile(rule, Order.class).getExpression();
        InstancesBinding data = new InstancesBinding();
        data.addInstance("self", order);
        Object value = expression.interpret(data).getValue();
        assertEquals(value, rules.evaluate(expression.toString(), order));
        assertEquals(value, expression.accept(new BaseExpressionVisitor()).interpret(data).getValue());
        return value;
    }

    @Test
    void includesBothBoundsInEitherDirection() throws Exception {
        assertEquals(List.of(1, 2, 3), run("1..units"));
        assertEquals(List.of(3, 2, 1), run("3..1"));
        assertEquals(List.of(-1, 0, 1), run("-1..1"));
        assertEquals(List.of(7), run("7..7"));
        assertEquals(List.of(2147483646, 2147483647), run("2147483646..2147483647"));
    }

    @Test
    void usesRangesAsListsOrMembershipTests() throws Exception {
        assertEquals(5050, run("(1..100) -> sum()"));
        assertEquals(true, run("units IN 1..3"));
        assertEquals(false, run("units IN 4..10"));
        assertEquals(6, run("def numbers := 1..3; numbers -> sum()"));
        assertEquals(List.of(2, 3), run("1..3 -> skip(1)"));
    }

    @Test
    void rejectsBadOrExcessiveBounds() {
        for (String rule : List.of("1..", "..3", "1..3.5", "1..2..3", "'a'..2")) {
            assertThrows(ExpressionParseException.class, () -> rules.compile(rule, Order.class), rule);
        }
        assertThrows(org.dvare.exceptions.interpreter.InterpretException.class, () -> run("1..1000001"));
    }
}
