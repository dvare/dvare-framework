package org.dvare.test.list;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.config.RuleConfiguration;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MatchingWorkflowTest {
    public record Order(String code, Integer units) {}

    private final RuleConfiguration rules = new RuleConfiguration();
    private final List<Order> orders = List.of(new Order("A", 3), new Order("B", 1), new Order("A", 2));

    private Object run(String rule, List<Order> batch) throws Exception {
        InstancesBinding data = new InstancesBinding();
        data.addInstance("self", batch);
        Order original = new Order("outer", 4);
        data.addInstance("row", original);
        Object result = rules.getEvaluator().evaluate(rules.compile(rule, Order.class), data);
        assertSame(original, data.getInstance("row"));
        return result;
    }

    @Test
    void matchesAndCollectsUsingALocalRowName() throws Exception {
        assertEquals(false, run("allMatch(row | row.units > 1)", orders));
        assertEquals(true, run("allMatch(row | row.units > 1)", List.of()));
        assertEquals(List.of(6, 2, 4), run("collect(row | row.units * 2)", orders));
        assertEquals(List.of(), run("collect(row | row.code)", List.of()));
    }

    @Test
    void iteratesCompleteTupleRowsAndProjectsFields() throws Exception {
        String rows = "def tmp.rows:TupleListType := TupleList(code, units); ";
        assertEquals(List.of("A", "B", "A"), run(rows + "collect(tmp.rows, row | row.code)", orders));
        assertEquals(true, run(rows + "allMatch(tmp.rows, row | row.units > 0)", orders));
        assertEquals(List.of(3, 1, 2), run(rows + "tmp.rows -> select(units)", orders));
    }

    @Test
    void selectsOneColumnOrReordersMultipleFields() throws Exception {
        assertEquals("A", run("def tmp.order:TupleType := toTuple(code, units); tmp.order -> get('code')", orders));
        assertEquals(1, run("def tmp.orders:TupleListType := TupleList(code, units); "
                + "tmp.orders -> getRow(2) -> get('units')", orders));
        assertEquals(List.of("A", "B", "A"), run("TupleList(code, units) -> select(units, code) -> values()", orders));
        assertEquals(List.of(6, 2, 4), run("def tmp.orders:TupleListType := TupleList(code, units); "
                + "collect(tmp.orders, row | row.units * 2)", orders));
    }

    @Test
    void comparesListParametersByMembershipInBothDirections() throws Exception {
        String allowed = "def tmp.codes:StringListType := ['A','B','C']; ";
        assertEquals(true, run(allowed + "insideComb(code, tmp.codes)", orders));
        assertEquals(false, run(allowed + "combExists(code, tmp.codes)", orders));
        assertEquals(true, run("insideExistsComb(code, ['B','A'])", orders));
        assertEquals(true, run("match(code, ['A'])", orders));
        assertEquals(true, run("match([], [])", orders));
    }

    @Test
    void supportsAllThreePredicatesAndCollectionOnChains() throws Exception {
        String rows = "TupleList(code, units) -> filter(units > 1) -> ";
        assertEquals(true, run(rows + "allMatch(units < 4)", orders));
        assertEquals(true, run(rows + "anyMatch(units = 2)", orders));
        assertEquals(true, run(rows + "noneMatch(units = 1)", orders));
        assertEquals(List.of(6, 4), run(rows + "collect(units * 2)", orders));
        assertEquals(10, run(rows + "collect(units * 2) -> sum()", orders));
        assertEquals(false, run("anyMatch(row | row.units > 2)", List.of()));
        assertEquals(true, run("noneMatch(row | row.units > 2)", List.of()));
        assertEquals(false, run("noneMatch(row | row.units = 1)", orders));
        assertEquals(true, run("anyMatch(row | row.units = 1)", orders));
    }

    @Test
    void combinationAliasesKeepTheOriginalMembershipRules() throws Exception {
        for (String name : List.of("insideComb", "InsideComb", "containsOnly", "ContainsOnly")) {
            assertEquals(true, run(name + "(code, ['A','B','C'])", orders));
            assertEquals(false, run(name + "(code, ['A'])", orders));
        }
        for (String name : List.of("combExists", "CombExists", "containsAll", "ContainsAll")) {
            assertEquals(true, run(name + "(code, ['A'])", orders));
            assertEquals(false, run(name + "(code, ['A','C'])", orders));
        }
        for (String name : List.of("insideExistsComb", "InsideExistsComb", "containsExactly", "ContainsExactly")) {
            assertEquals(true, run(name + "(code, ['B','A'])", orders));
            assertEquals(false, run(name + "(code, ['A','B','C'])", orders));
            assertEquals(false, run(name + "(code, ['B'])", orders));
        }
    }

    @Test
    void rejectsRetiredSyntaxAndIncompleteScopes() {
        for (String rule : List.of("forAll self row | true endForAll", "forEach self row | row.code endForEach",
                "allMatch row | true endAllMatch", "collect row | row.code endCollect",
                "anyMatch(row | true", "noneMatch(row | )", "collect()")) {
            assertThrows(ExpressionParseException.class, () -> rules.compile(rule, Order.class));
        }
    }

    @Test
    void rejectsNonBooleanPredicatesAndInvalidMatchFlagsDuringCompilation() {
        for (String rule : List.of("allMatch(row | row.units)", "anyMatch(row | row.code)",
                "noneMatch(row | row.units * 2)", "TupleList(code, units) -> filter(units)",
                "match(code, ['A'], 'invalid')", "match(code, ['A'], false, true, false)")) {
            assertThrows(ExpressionParseException.class, () -> rules.compile(rule, Order.class), rule);
        }
    }
}
