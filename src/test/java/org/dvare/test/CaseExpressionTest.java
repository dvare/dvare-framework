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
        assertEquals("B", run("CASE WHEN 85 >= 90 THEN 'A' WHEN 85 >= 80 THEN 'B' ELSE 'F' ENDCASE"));
        assertEquals(1, run("CASE 'PAID' WHEN 'PAID' THEN 1 WHEN 'PAID' THEN 2 ELSE 1 / 0 ENDCASE"));
        assertEquals(3, run("CASE 2 WHEN 1 THEN 4 ELSE CASE WHEN true THEN 3 ELSE 0 ENDCASE ENDCASE"));
        assertNull(run("CASE 1 WHEN 2 THEN 3 ENDCASE"));
        assertEquals(true, run("3 = CASE WHEN false THEN 1 ELSE 3 ENDCASE"));
    }

    @Test
    void reusesTheSameExpressionForDifferentInputs() throws Exception {
        Expression parsed = rules.compile("CASE WHEN units > 2 THEN 'bulk' ELSE 'single' ENDCASE", Input.class).getExpression();
        InstancesBinding data = new InstancesBinding();
        data.addInstance("self", new Input(4));
        assertEquals("bulk", parsed.interpret(data).getValue());
        data.addInstance("self", new Input(1));
        assertEquals("single", parsed.interpret(data).getValue());
    }

    @Test
    void assignsOnlyTheSelectedBranchForIfAndBothCaseForms() throws Exception {
        for (String decision : List.of(
                "IF units >= 2 THEN fee := 5 ELSE fee := 10 ENDIF",
                "CASE WHEN units >= 2 THEN fee := 5 WHEN units >= 1 THEN fee := 10 ELSE fee := 99 ENDCASE",
                "CASE units WHEN 3 THEN fee := 5 ELSE fee := 10 ENDCASE")) {
            String rule = "def fee := 0; " + decision + "; fee";
            Expression parsed = rules.compile(rule, Input.class).getExpression();
            Expression printed = rules.compile(parsed.toString(), Input.class).getExpression();
            for (Expression expression : List.of(parsed, printed)) {
                InstancesBinding data = new InstancesBinding();
                data.addInstance("self", new Input(3));
                assertEquals(5, expression.interpret(data).getValue());
                data.addInstance("self", new Input(1));
                assertEquals(10, expression.interpret(data).getValue());
            }
        }
    }

    @Test
    void nestsIfAndCaseAndKeepsTheOuterBranchBoundaries() throws Exception {
        assertEquals(2, run("CASE WHEN false THEN 1 ELSE IF true THEN 2 ELSE 3 ENDIF ENDCASE"));
        assertEquals(3, run("CASE WHEN true THEN IF false THEN 1 ELSE IF false THEN 2 ELSE 3 ENDIF ELSE 4 ENDCASE"));
        assertEquals(4, run("IF true THEN CASE 1 WHEN 1 THEN 4 ELSE 5 ENDCASE ELSE 6 ENDIF"));
        assertEquals(false, run("IF false THEN 1 ENDIF"));
        assertNull(run("CASE WHEN false THEN 1 ENDCASE"));
    }

    @Test
    void printsTheExplicitTerminatorForEarlyPreviewRules() throws Exception {
        Expression expression = rules.compile("CASE WHEN true THEN 7 END", Input.class).getExpression();
        assertTrue(expression.toString().endsWith("ENDCASE"));
        assertEquals(7, run(expression.toString()));
    }

    @Test
    void rejectsMissingBranchesAndDelimiters() {
        for (String rule : List.of("CASE ENDCASE", "CASE WHEN THEN 1 ENDCASE", "CASE WHEN true THEN ENDCASE",
                "CASE WHEN true THEN 1", "CASE 1 WHEN 2 ELSE 3 ENDCASE")) {
            assertThrows(ExpressionParseException.class, () -> run(rule), rule);
        }
    }
}
