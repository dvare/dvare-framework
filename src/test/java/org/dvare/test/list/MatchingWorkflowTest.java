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
        assertEquals(false, run("allMatch row | row.units > 1 endAllMatch", orders));
        assertEquals(true, run("allMatch row | row.units > 1 endAllMatch", List.of()));
        assertEquals(List.of(6, 2, 4), run("collect row | row.units * 2 endCollect", orders));
        assertEquals(List.of(), run("collect row | row.code endCollect", List.of()));
    }

    @Test
    void iteratesCompleteTupleRowsAndProjectsFields() throws Exception {
        String rows = "def tmp.rows:TupleListType := TupleList(code, units); ";
        assertEquals(List.of("A", "B", "A"), run(rows + "collect tmp.rows row | row.code endCollect", orders));
        assertEquals(true, run(rows + "allMatch tmp.rows row | row.units > 0 endAllMatch", orders));
        assertEquals(List.of(3, 1, 2), run(rows + "tmp.rows -> select(units)", orders));
    }

    @Test
    void selectsOneColumnOrReordersMultipleFields() throws Exception {
        assertEquals("A", run("def tmp.order:TupleType := toTuple(code, units); tmp.order -> get('code')", orders));
        assertEquals(1, run("def tmp.orders:TupleListType := TupleList(code, units); "
                + "tmp.orders -> getRow(2) -> get('units')", orders));
        assertEquals(List.of("A", "B", "A"), run("TupleList(code, units) -> select(units, code) -> values()", orders));
        assertEquals(List.of(6, 2, 4), run("def tmp.orders:TupleListType := TupleList(code, units); "
                + "collect tmp.orders row | row.units * 2 endCollect", orders));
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
    void rejectsRetiredSyntaxAndMismatchedTerminators() {
        for (String rule : List.of("forAll self row | true endForAll", "forEach self row | row.code endForEach",
                "allMatch row | true endCollect", "collect row | endCollect")) {
            assertThrows(ExpressionParseException.class, () -> rules.compile(rule, Order.class));
        }
    }
}
