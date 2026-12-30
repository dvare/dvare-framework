package org.dvare.test;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.config.RuleConfiguration;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.BaseExpressionVisitor;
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
        assertEquals(107.1f, (Float) run("LET total := 10.0 * 10.0; let discount := total * 0.10; "
                + "LET tax := (total - discount) * 0.19; total - discount + tax"), 0.001f);
        assertEquals(18, run("LET total := 5 * 4; let discount := 2; total - discount"));
        assertEquals("ABC", run("LET label := 'abc'; label -> toUpperCase()"));
        assertEquals(6, run("LET items := [1,2,3]; items -> sum()"));
        assertEquals(9, run("LET n := 2 + 1; n * n"));
    }

    @Test
    void acceptsEverySpellingForAssignmentsAndPredicates() throws Exception {
        for (String keyword : List.of("def", "Def", "DEF", "let", "Let", "LET")) {
            assertEquals(150, run(keyword + " total:IntegerType := 100; total := total + 50; total"));
            assertEquals(List.of(2, 3), run("[1,2,3] -> filter(" + keyword + " n | n > 1)"));
            assertEquals(12, run(keyword + " n := 3; n * 4"));
            assertEquals(List.of(20, 30), run("[10,20,30] -> filter(" + keyword + " x:IntegerType > 10)"));
        }
    }

    @Test
    void evaluatesTheEntireLastExpressionAndCopiesItsScope() throws Exception {
        String rule = "def total := 30; let fee := total / 10; total + fee";
        Expression parsed = rules.compile(rule, Input.class).getExpression();
        Expression copy = parsed.accept(new BaseExpressionVisitor());
        InstancesBinding data = new InstancesBinding();
        assertEquals(33, copy.interpret(data).getValue());
        assertTrue(data.getInstances().isEmpty());
        assertEquals(33, run(rule));
    }

    @Test
    void bindsNamedTupleRowsAndKeepsExplicitContexts() throws Exception {
        String source = "TupleList(units) -> filter(def row | row.units > 1) -> select(units)";
        InstancesBinding data = new InstancesBinding();
        data.addInstance("self", List.of(new Input(1), new Input(3)));
        assertEquals(List.of(3), rules.getEvaluator().evaluate(rules.compile(source, Input.class), data));
        String assignment = "let tmp.result:IntegerType := 8; def n := tmp.result; n * 2";
        assertEquals(16, rules.compile(assignment, Input.class).getExpression().interpret(data).getValue());
        assertNotNull(data.getInstance("tmp"));
    }

    @Test
    void reusesParsedLocalsWithoutMutatingTheCaller() throws Exception {
        String rule = "LET total := units * 10; let discount := total * 2; discount + total";
        Expression parsed = rules.compile(rule, Input.class).getExpression();
        InstancesBinding data = new InstancesBinding();
        data.addInstance("self", new Input(4));
        assertEquals(120, parsed.interpret(data).getValue());
        data.addInstance("self", new Input(1));
        assertEquals(30, parsed.interpret(data).getValue());
        assertEquals(1, data.getInstances().size());
    }

    @Test
    void rejectsMissingValuesDuplicateNamesAndForwardReferences() {
        for (String rule : List.of("LET x", "LET x :=; x", "LET x := 1 RETURN", "def true := 1",
                "LET x := 1; LET x := 2; x", "LET a := b; LET b := 1; a")) {
            assertThrows(ExpressionParseException.class, () -> run(rule), rule);
        }
    }
}
