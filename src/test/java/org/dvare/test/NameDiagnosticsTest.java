package org.dvare.test;

import org.dvare.config.RuleConfiguration;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class NameDiagnosticsTest {
    private final RuleConfiguration rules = new RuleConfiguration();
    public record Order(String code, Integer units) {}
    @Test
    void suggestsFieldsAtTheOriginalOffset() {
        for (String rule : List.of("  unts > 2", "3 + unts", "TupleList(code,units) -> sort(unts DESC)",
                "TupleList(code,units) -> select(unts)", "TupleList(code,units) -> groupBy(unts)",
                "TupleList(code,units) -> filter(unts > 1)")) {
            ExpressionParseException error = assertThrows(ExpressionParseException.class,
                    () -> rules.compile(rule, Order.class));
            assertEquals(rule.indexOf("unts"), error.getPosition(), rule);
            assertTrue(error.getMessage().contains("Did you mean 'units'?"), error.getMessage());
            assertTrue(error.getMessage().contains("Available fields: code, units"), error.getMessage());
        }
    }

    @Test
    void avoidsMisleadingHintsAndKeepsContextNames() {
        ExpressionParseException qualified = assertThrows(ExpressionParseException.class,
                () -> rules.compile("self.untis", Order.class));
        assertTrue(qualified.getMessage().contains("self.units"));
        ExpressionParseException unknown = assertThrows(ExpressionParseException.class,
                () -> rules.compile("unrelated", Order.class));
        assertFalse(unknown.getMessage().contains("Did you mean"));
        assertFalse(unknown.getMessage().contains("$locals"));
    }
}
