package org.dvare.test;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.config.RuleConfiguration;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CollectionOperationsTest {
    private final RuleConfiguration rules = new RuleConfiguration();

    private Object run(String rule) throws Exception {
        Expression parsed = rules.compile(rule, Input.class).getExpression();
        Object value = parsed.interpret(new InstancesBinding()).getValue();
        Expression printed = rules.compile(parsed.toString(), Input.class).getExpression();
        assertEquals(value, printed.interpret(new InstancesBinding()).getValue());
        return value;
    }

    public record Input(Integer units) {}

    @Test
    void findsWholeTupleRows() throws Exception {
        InstancesBinding data = new InstancesBinding();
        data.addInstance("self", List.of(new Input(1), new Input(3)));
        String rule = "TupleList(units) -> findFirst(units > 1) -> get('units')";
        assertEquals(3, rules.getEvaluator().evaluate(rules.compile(rule, Input.class), data));
    }

    @Test
    void searchesAndPartitionsInEncounterOrder() throws Exception {
        assertEquals(2, run("[1,2,3] -> findFirst(x > 1)"));
        assertEquals(3, run("[1,2,3] -> findLast(x > 1)"));
        assertNull(run("[1,2,3] -> findLast(x > 9)"));
        assertEquals(true, run("[1,2,3] -> anyMatch(x > 2)"));
        assertEquals(true, run("[1,2,3] -> noneMatch(x < 0)"));
        assertEquals(List.of(List.of(2, 3), List.of(1)), run("[1,2,3] -> partition(x > 1)"));
        assertThrows(ExpressionParseException.class, () -> run("[1] -> findFirst(1)"));
    }

    @Test
    void transformsNestedListsAndUsesOneBasedPositions() throws Exception {
        assertEquals(List.of(1, 2, 3, 4), run("[[1,2],[],[3,4]] -> flatten()"));
        assertEquals(List.of(3, 2, 1), run("[1,2,3] -> reverse()"));
        assertEquals(2, run("[10,20,30] -> indexOf(20)"));
        assertEquals(0, run("[10,20,30] -> indexOf(9)"));
        assertThrows(ExpressionParseException.class, () -> run("[1] -> reverse(1)"));
    }
}
