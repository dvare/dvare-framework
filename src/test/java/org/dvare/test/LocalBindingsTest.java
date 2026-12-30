package org.dvare.test;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.config.RuleConfiguration;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LocalBindingsTest {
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
    void evaluatesBindingsInOrderAndRoundTrips() throws Exception {
        assertEquals(107.1f, (Float) run("LET total := 10.0 * 10.0 LET discount := total * 0.10 "
                + "LET tax := (total - discount) * 0.19 RETURN total - discount + tax"), 0.001f);
        assertEquals(18, run("LET total := 5 * 4 LET discount := 2 RETURN total - discount"));
        assertEquals("ABC", run("LET label := 'abc' RETURN label -> toUpperCase()"));
        assertEquals(6, run("LET items := [1,2,3] RETURN items -> sum()"));
        assertEquals(9, run("LET n := 2 + 1; RETURN n * n"));
    }

    @Test
    void reusesParsedLocalsWithoutMutatingTheCaller() throws Exception {
        String rule = "LET total := units * 10 LET discount := total * 2 RETURN discount + total";
        Expression parsed = rules.compile(rule, Input.class).getExpression();
        InstancesBinding data = new InstancesBinding();
        data.addInstance("self", new Input(4));
        assertEquals(120, parsed.interpret(data).getValue());
        data.addInstance("self", new Input(1));
        assertEquals(30, parsed.interpret(data).getValue());
        assertNull(data.getInstance("local"));
    }

    @Test
    void rejectsMissingValuesDuplicateNamesAndForwardReferences() {
        for (String rule : List.of("LET x := 1", "LET x := RETURN x", "LET x := 1 RETURN",
                "LET x := 1 LET x := 2 RETURN x", "LET a := b LET b := 1 RETURN a")) {
            assertThrows(ExpressionParseException.class, () -> run(rule), rule);
        }
    }
}
