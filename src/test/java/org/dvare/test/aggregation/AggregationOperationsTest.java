package org.dvare.test.aggregation;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.rule.RuleBinding;
import org.dvare.config.RuleConfiguration;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.BaseExpressionVisitor;
import org.dvare.expression.Expression;
import org.dvare.util.Tuple;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AggregationOperationsTest {
    public record Sale(String category, BigDecimal price, Integer units) {}

    private final RuleConfiguration rules = new RuleConfiguration();
    private final List<Sale> sales = List.of(
            new Sale("Books", new BigDecimal("10.00"), 1),
            new Sale("Games", null, 2),
            new Sale("Books", new BigDecimal("20.00"), 3));

    @Test
    void supportsDecimalAggregatesWithoutRoundingThroughFloat() throws Exception {
        List<Sale> prices = List.of(
                new Sale("A", new BigDecimal("1.10"), 1),
                new Sale("B", new BigDecimal("2.20"), 1),
                new Sale("C", null, 1));
        check("price -> sum()", new BigDecimal("3.30"), prices);
        check("price -> mean()", new BigDecimal("1.65"), prices);
        check("price -> median()", new BigDecimal("1.65"), prices);
        check("price -> minimum()", new BigDecimal("1.10"), prices);
        check("price -> maximum()", new BigDecimal("2.20"), prices);
        check("price -> sum()", BigDecimal.ZERO, List.of());
        check("price -> mean()", null, List.of());

        List<Sale> duplicates = List.of(
                new Sale("A", new BigDecimal("1.10"), 1),
                new Sale("B", new BigDecimal("2.20"), 1),
                new Sale("C", new BigDecimal("2.200"), 1));
        check("price -> mode()", new BigDecimal("2.20"), duplicates);
    }

    @Test
    void preservesIntegerResultsAndReportsOverflowAndInvalidArguments() throws Exception {
        check("[1,2] -> mean()", 1, sales);
        check("[1,2] -> median()", 1, sales);
        assertThrows(InterpretException.class, () -> evaluate("[2147483647,1] -> sum()", sales));
        assertThrows(InterpretException.class, () -> evaluate("['x'] -> minimum()", sales));
        for (String operation : List.of("sum", "mean", "median", "minimum", "maximum", "mode", "size",
                "count", "shortest", "longest")) {
            String rule = "[1,2] -> " + operation + "(99)";
            ExpressionParseException error = assertThrows(ExpressionParseException.class,
                    () -> rules.compile(rule, Sale.class));
            assertEquals(rule.indexOf("99"), error.getPosition(), rule);
        }
    }

    @Test
    void aggregatesStringsAndUsesTheFirstValueForTies() throws Exception {
        check("['IT','HR','IT'] -> mode()", "IT", sales);
        check("['A','B','B','A'] -> mode()", "A", sales);
        check("['long','aa','bb'] -> shortest()", "aa", sales);
        check("['xx','yy','z'] -> longest()", "xx", sales);
        check("['warehouse','hub','depot'] -> shortest()", "hub", sales);
        check("['A12','PRIORITY-7'] -> longest()", "PRIORITY-7", sales);
        check("[] -> mode()", null, sales);
        check("[] -> longest()", null, sales);
        check("category -> shortest()", null, List.of(new Sale(null, null, 0)));
        check("category -> sum()", "BooksGamesBooks", sales);
    }

    @Test
    void countsValuesWithoutCountingNulls() throws Exception {
        check("price -> count()", 2, sales);
        check("price -> size()", 3, sales);
        check("[] -> count()", 0, sales);
    }

    @Test
    void computesWeightedMeanAndHandlesMissingAndZeroWeights() throws Exception {
        String rule = "TupleList(price, units) -> weightedMean(price, units)";
        check(rule, new BigDecimal("17.50"), sales);
        check(rule, null, List.of(new Sale("A", BigDecimal.TEN, 0), new Sale("B", BigDecimal.ONE, null)));
        check(rule, null, List.of());
        assertThrows(InterpretException.class, () -> evaluate(rule, List.of(new Sale("A", BigDecimal.TEN, -1))));
        assertThrows(ExpressionParseException.class,
                () -> rules.compile("TupleList(category, units) -> weightedMean(category, units)", Sale.class));
    }

    @Test
    void groupsRowsByFirstAppearanceAndKeepsTheRowsAvailableForAggregation() throws Exception {
        String grouped = "TupleList(category, units) -> groupBy(category)";
        check(grouped + " -> select(key, count)", List.of(
                new Tuple(Map.of("key", "Books", "count", 2)),
                new Tuple(Map.of("key", "Games", "count", 1))), sales);
        check(grouped + " -> map(let g:TupleType | g.rows -> values() -> sum())", List.of(4, 2), sales);
        check(grouped + " -> select(count)", List.of(), List.of());
        check(grouped + " -> select(count)", List.of(2), List.of(new Sale(null, null, 1), new Sale(null, null, 2)));
        assertThrows(ExpressionParseException.class,
                () -> rules.compile("TupleList(category, units) -> groupBy(missing)", Sale.class));
    }

    /** Verify evaluation, visitor copying, and printed rule round trips against the same batch. */
    private void check(String source, Object expected, List<Sale> rows) throws Exception {
        RuleBinding rule = rules.compile(source, Sale.class);
        assertEquals(expected, rules.getEvaluator().evaluate(rule, data(rows)), source);
        Expression copy = rule.getExpression().accept(new BaseExpressionVisitor());
        assertEquals(expected, rules.getEvaluator().evaluate(new RuleBinding(copy), data(rows)), source);
        assertEquals(expected, evaluate(copy.toString(), rows), copy.toString());
    }

    private Object evaluate(String source, List<Sale> rows) throws Exception {
        return rules.getEvaluator().evaluate(rules.compile(source, Sale.class), data(rows));
    }

    private InstancesBinding data(List<Sale> rows) {
        InstancesBinding data = new InstancesBinding();
        data.addInstance("self", rows);
        return data;
    }
}
