package org.dvare.test;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.config.RuleConfiguration;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CaseExpressionTest {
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
    void selectsFirstMatchingBranchAndSkipsUnusedResults() throws Exception {
        assertEquals("B", run("CASE WHEN 85 >= 90 THEN 'A' WHEN 85 >= 80 THEN 'B' ELSE 'F' END"));
        assertEquals(1, run("CASE 'PAID' WHEN 'PAID' THEN 1 WHEN 'PAID' THEN 2 ELSE 1 / 0 END"));
        assertEquals(3, run("CASE 2 WHEN 1 THEN 4 ELSE CASE WHEN true THEN 3 ELSE 0 END END"));
        assertNull(run("CASE 1 WHEN 2 THEN 3 END"));
        assertEquals(true, run("3 = CASE WHEN false THEN 1 ELSE 3 END"));
    }

    @Test
    void reusesTheSameExpressionForDifferentInputs() throws Exception {
        Expression parsed = rules.compile("CASE WHEN units > 2 THEN 'bulk' ELSE 'single' END", Input.class).getExpression();
        InstancesBinding data = new InstancesBinding();
        data.addInstance("self", new Input(4));
        assertEquals("bulk", parsed.interpret(data).getValue());
        data.addInstance("self", new Input(1));
        assertEquals("single", parsed.interpret(data).getValue());
    }

    @Test
    void rejectsMissingBranchesAndDelimiters() {
        for (String rule : List.of("CASE END", "CASE WHEN THEN 1 END", "CASE WHEN true THEN END",
                "CASE WHEN true THEN 1", "CASE 1 WHEN 2 ELSE 3 END")) {
            assertThrows(ExpressionParseException.class, () -> run(rule), rule);
        }
    }
}
