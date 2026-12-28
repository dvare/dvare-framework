package org.dvare.test.list;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.rule.RuleBinding;
import org.dvare.config.RuleConfiguration;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.BaseExpressionVisitor;
import org.dvare.expression.Expression;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ListSliceAndMembershipTest {
    public record Item(String code, Integer units) {}

    private final RuleConfiguration configuration = new RuleConfiguration();

    @Test
    void documentsSixExecutableOperations() throws Exception {
        check("[1,2,2,3] -> distinct()", List.of(1, 2, 3));
        check("[1,2,3] -> take(2)", List.of(1, 2));
        check("[1,2,3] -> skip(1)", List.of(2, 3));
        check("coalesce(null, 'Default')", "Default");
        check("containsAny(['A','B'], ['B','C'])", true);
        check("containsNone(['A','B'], ['C'])", true);
    }

    @Test
    void preservesListOrderAndHandlesCountsOutsideListSize() throws Exception {
        check("[3,1,3] -> take(9)", List.of(3, 1, 3));
        check("[3,1,3] -> skip(9)", List.of());
        check("[3,1,3] -> take(0)", List.of());
        check("[3,1,3] -> skip(0)", List.of(3, 1, 3));
        check("[] -> take(2)", List.of());
        check("[1,2,3] -> skip(1) -> take(units - 1)", List.of(2));
    }

    @Test
    void validatesSliceCounts() {
        for (String rule : List.of("[1,2] -> take()", "[1,2] -> skip(1,2)",
                "[1,2] -> take(-1)", "[1,2] -> skip('1')")) {
            assertThrows(ExpressionParseException.class, () -> configuration.compile(rule, Item.class), rule);
        }

        assertThrows(InterpretException.class,
                () -> configuration.evaluate("[1,2] -> take(units)", new Item("A", -1)));
    }

    @Test
    void comparesOverlapWithoutCountingDuplicates() throws Exception {
        check("containsAny(['A','B'], ['C'])", false);
        check("containsNone(['A','B'], ['B','B'])", false);
        check("containsAny([], ['A'])", false);
        check("containsNone(['A'], [])", true);
        check("containsAny([' A '], ['A'])", false);
        assertThrows(ExpressionParseException.class,
                () -> configuration.compile("containsAny(['A'] ['A'])", Item.class));
    }

    @Test
    void keepsNamedRowsAvailableAfterSlicing() throws Exception {
        InstancesBinding batch = new InstancesBinding();
        batch.addInstance("self", List.of(new Item("C", 3), new Item("A", 1), new Item("B", 2)));
        String rule = "TupleList(code, units) -> sort(units DESC) -> skip(1) -> take(1) -> select(code)";
        RuleBinding binding = configuration.compile(rule, Item.class);
        assertEquals(List.of("B"), configuration.getEvaluator().evaluate(binding, batch));
    }

    @Test
    void evaluatesTheFallbackOnlyForNullInBothCoalesceForms() throws Exception {
        check("coalesce('ready', 'invalid' -> toDecimal())", "ready");
        check("coalesce(coalesce(null, null), 'Default')", "Default");
        check("null -> coalesce('Default')", "Default");
        check("coalesce('', 'Default')", "");
        check("coalesce(true, false)", true);
        check("coalesce(null, (1 + 2) * 3)", 9);
    }

    /** Evaluate the parsed rule as well as a printed copy, such as [1,2,3] -> skip(1). */
    private void check(String source, Object expected) throws Exception {
        RuleBinding rule = configuration.compile(source, Item.class);
        Item input = new Item("A", 2);
        assertEquals(expected, configuration.getEvaluator().evaluate(rule, input), source);
        Expression copy = rule.getExpression().accept(new BaseExpressionVisitor());
        assertEquals(expected, configuration.evaluate(copy.toString(), input), copy.toString());
    }
}
