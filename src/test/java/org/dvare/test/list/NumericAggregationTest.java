package org.dvare.test.list;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.binding.rule.RuleBinding;
import org.dvare.config.RuleConfiguration;
import org.dvare.expression.Expression;
import org.dvare.test.dataobjects.ListTestModel;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class NumericAggregationTest {
    private final RuleConfiguration config = new RuleConfiguration();

    private Object evaluate(String rule, int... values) throws Exception {
        ContextsBinding types = new ContextsBinding();
        types.addContext("self", ListTestModel.class);
        Expression expression = config.getParser().fromString(rule, types);
        List<ListTestModel> rows = new ArrayList<>();
        for (int value : values) {
            ListTestModel row = new ListTestModel();
            row.setVariable2(value);
            row.setVariable3((float) value);
            rows.add(row);
        }
        InstancesBinding data = new InstancesBinding();
        data.addInstance("self", rows);
        return config.getEvaluator().evaluate(new RuleBinding(expression), data);
    }

    @Test
    void medianUsesSortedMiddleValues() throws Exception {
        assertEquals(3, evaluate("Variable2 -> median()", 3, 1, 3));
        assertEquals(2.5f, evaluate("Variable3 -> median()", 4, 2, 3, 1));
        assertEquals(2f, evaluate("Variable3 -> median()", 1, 3));
        assertEquals(Integer.MAX_VALUE, evaluate("Variable2 -> median()", Integer.MAX_VALUE, Integer.MAX_VALUE));
    }

    @Test
    void handlesNegativeValuesAndTiedModes() throws Exception {
        assertEquals(-3f, evaluate("Variable3 -> maximum()", -5, -9, -3));
        assertEquals(0f, evaluate("Variable3 -> maximum()", 0, -1));
        assertEquals(3, evaluate("Variable2 -> mode()", 3, 1, 1, 3));
        assertEquals(Integer.MAX_VALUE, evaluate("Variable2 -> mean()", Integer.MAX_VALUE, Integer.MAX_VALUE));
    }

    @Test
    void emptyStatisticsAreUndefined() throws Exception {
        for (String name : List.of("median", "mean", "mode", "minimum", "maximum")) {
            assertNull(evaluate("Variable2 -> " + name + "()"), name);
            assertNull(evaluate("Variable3 -> " + name + "()"), name);
        }
        assertEquals(0, evaluate("Variable2 -> sum()"));
        assertEquals(0, evaluate("Variable2 -> size()"));
    }

    @Test
    void constantPredicatesSelectAllOrNone() throws Exception {
        assertEquals(List.of(), evaluate("Variable2 -> filter(false)", 1, 2));
        assertEquals(List.of(1, 2), evaluate("Variable2 -> filter(true)", 1, 2));
    }

    @Test
    void returnsNullForIndexPastLastItem() throws Exception {
        assertNull(evaluate("Variable2 -> getItem(3)", 10, 20));
        assertNull(evaluate("Variable2 -> getItem(1)"));
    }

    @Test
    void returnsNullForNonPositiveOneBasedIndex() throws Exception {
        assertNull(evaluate("Variable2 -> getItem(0)", 10, 20));
        assertNull(evaluate("Variable2 -> getItem(-1)", 10, 20));
    }

    @Test
    void reportsMissingItemWithoutMatchingAnotherValue() throws Exception {
        assertEquals(false, evaluate("Variable2 -> hasItem(30)", 10, 20));
        assertEquals(0, evaluate("Variable2 -> itemPosition(30)", 10, 20));
    }

    @Test
    void returnsFirstPositionOfRepeatedItem() throws Exception {
        assertEquals(2, evaluate("Variable2 -> itemPosition(20)", 10, 20, 20));
    }

    @Test
    void sumsNegativeAndPositiveFloats() throws Exception {
        assertEquals(-2f, evaluate("Variable3 -> sum()", -5, 1, 2));
    }
}
