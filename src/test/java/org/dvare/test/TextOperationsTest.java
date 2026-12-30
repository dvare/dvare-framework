package org.dvare.test;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.config.RuleConfiguration;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.junit.jupiter.api.Test;


import static org.junit.jupiter.api.Assertions.*;

class TextOperationsTest {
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
    void transformsAndCountsWords() throws Exception {
        assertEquals("Hello world", run("'hello world' -> capitalize()"));
        assertEquals("Hello  World", run("'hello  world' -> titleCase()"));
        assertEquals(2, run("' hello   world ' -> wordCount()"));
        assertEquals(0, run("'' -> wordCount()"));
        assertEquals("abcabcabc", run("'abc' -> repeat(3)"));
        assertEquals("00042", run("'42' -> padLeft(5,'0')"));
        assertEquals("John", run("'John Smith' -> substringBefore(' ')"));
        assertEquals("Smith", run("'John Smith' -> substringAfter(' ')"));
        assertEquals("John", run("'John' -> substringAfter(' ')"));
    }

    @Test
    void matchesWholeStringsAndRejectsInvalidArguments() throws Exception {
        assertEquals(true, run("'abc123' -> matches('[a-z]+[0-9]+')"));
        assertEquals(false, run("'abc123' -> matches('[a-z]+')"));
        assertThrows(ExpressionParseException.class, () -> run("'a' -> repeat()"));
        assertThrows(org.dvare.exceptions.interpreter.InterpretException.class, () -> run("'x' -> repeat(-1)"));
        assertThrows(org.dvare.exceptions.interpreter.InterpretException.class, () -> run("'x' -> matches('[')"));
    }
}
