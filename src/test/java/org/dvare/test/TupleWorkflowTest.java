package org.dvare.test;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.config.RuleConfiguration;
import org.dvare.util.Tuple;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.InstanceOfAssertFactories.list;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TupleWorkflowTest {
    public record Employee(Integer id, String name, Integer salary, String department, Boolean active) {}

    private final RuleConfiguration rules = new RuleConfiguration();
    private final List<Employee> employees = List.of(
            new Employee(1, "Hammad", 8000, "IT", true),
            new Employee(2, "Ali", 5000, "HR", true),
            new Employee(3, "Ahmed", 9500, "IT", true),
            new Employee(4, "Sarah", 7000, "IT", false));

    private Object run(String rule, List<Employee> rows) throws Exception {
        InstancesBinding data = new InstancesBinding();
        data.addInstance("self", rows);
        return rules.getEvaluator().evaluate(rules.compile(rule, Employee.class), data);
    }

    @Test
    void retrievesCompleteFirstAndLastRowsAndNamedFieldsAfterAssignment() throws Exception {
        String tuples = "TupleList(id, name, salary, department, active)";
        assertEquals(new Tuple(Map.of("id", 1, "name", "Hammad", "salary", 8000,
                "department", "IT", "active", true)), run(tuples + " -> first()", employees));
        assertEquals("Sarah", run(tuples + " -> last() -> get('name')", employees));
        assertEquals(5000, run("def tmp.rows:TupleListType := " + tuples
                + "; def tmp.row:TupleType := tmp.rows -> getItem(2); tmp.row -> get('salary')", employees));
        assertNull(run(tuples + " -> getItem(5)", employees));
        assertNull(run(tuples + " -> first() -> get('name')", List.of()));
    }

    @Test
    void getRowAndGetItemReturnTheSameCompleteRow() throws Exception {
        String tuples = "TupleList(id, name, salary)";
        Tuple expected = new Tuple(Map.of("id", 2, "name", "Ali", "salary", 5000));

        for (String lookup : List.of("GetItem", "getItem", "GetRow", "getRow")) {
            assertEquals(expected, run(tuples + " -> " + lookup + "(2)", employees));
            assertEquals(5000, run(tuples + " -> " + lookup + "(2) -> get('salary')", employees));
            assertNull(run(tuples + " -> " + lookup + "(5)", employees));
            assertEquals(20, run("[10,20] -> " + lookup + "(2)", employees));
        }
    }

    @Test
    void hasRowAndHasItemCheckTheSameMembership() throws Exception {
        String tuples = "TupleList(id, name)";
        for (String membership : List.of("HasItem", "hasItem", "HasRow", "hasRow")) {
            String present = tuples + " -> " + membership + "(toTuple(id, name))";
            assertEquals(true, run(present, employees));
            assertEquals(false, run(tuples + " -> filter(id > 1) -> "
                    + membership + "(toTuple(id, name))", employees));
            assertEquals(true, run("[10,20] -> " + membership + "(20)", employees));
        }
    }

    @Test
    void collectsFirstTupleFieldInCurrentRowOrder() throws Exception {
        String sorted = "TupleList(id, name, salary) -> sort(salary DESC)";
        assertThat(run(sorted + " -> keys()", employees))
                .asInstanceOf(list(Integer.class)).containsExactly(3, 1, 4, 2);
        assertThat(run(sorted + " -> select(name, id) -> keys()", employees))
                .asInstanceOf(list(String.class)).containsExactly("Ahmed", "Hammad", "Sarah", "Ali");
        assertThat(run(sorted + " -> keys()", List.of()))
                .asInstanceOf(list(Integer.class)).isEmpty();
        assertEquals(10, run("def tmp.rows:TupleListType := " + sorted + "; tmp.rows -> keys() -> sum()", employees));
    }

    @Test
    void collectsLastTupleFieldInCurrentRowOrder() throws Exception {
        String sorted = "TupleList(id, name, salary) -> sort(salary DESC)";
        assertThat(run(sorted + " -> values()", employees))
                .asInstanceOf(list(Integer.class)).containsExactly(9500, 8000, 7000, 5000);
        assertThat(run(sorted + " -> select(name, id) -> values()", employees))
                .asInstanceOf(list(Integer.class)).containsExactly(3, 1, 4, 2);
        assertThat(run(sorted + " -> values()", List.of()))
                .asInstanceOf(list(Integer.class)).isEmpty();
        assertEquals(29500, run("def tmp.rows:TupleListType := " + sorted + "; tmp.rows -> values() -> sum()", employees));
    }

    @Test
    void keepsNullTupleValuesAndTheDeclaredTypeOfAnEmptyProjection() throws Exception {
        List<Employee> rows = List.of(new Employee(5, null, 6000, "IT", true), employees.get(0));
        assertThat(run("TupleList(id, name) -> values()", rows))
                .asInstanceOf(list(String.class)).containsExactly(null, "Hammad");

        String rule = "TupleList(id, name) -> values() -> sum()";
        assertEquals("", run(rule, List.of()));
        org.dvare.expression.Expression copy = rules.compile(rule, Employee.class).getExpression()
                .accept(new org.dvare.expression.BaseExpressionVisitor());
        InstancesBinding data = new InstancesBinding();
        data.addInstance("self", List.of());
        assertEquals("", rules.getEvaluator().evaluate(new org.dvare.binding.rule.RuleBinding(copy), data));
    }

    @Test
    void retainsNullKeysAndPreservesTheKeyTypeForEmptyResults() throws Exception {
        List<Employee> rows = List.of(new Employee(1, null, 8000, "IT", true), employees.get(0));
        assertThat(run("TupleList(name, id) -> keys()", rows))
                .asInstanceOf(list(String.class)).containsExactly(null, "Hammad");

        String rule = "TupleList(name, id) -> keys() -> sum()";
        assertEquals("", run(rule, List.of()));
        org.dvare.expression.Expression copy = rules.compile(rule, Employee.class).getExpression()
                .accept(new org.dvare.expression.BaseExpressionVisitor());
        InstancesBinding data = new InstancesBinding();
        data.addInstance("self", List.of());
        assertEquals("", rules.getEvaluator().evaluate(new org.dvare.binding.rule.RuleBinding(copy), data));
    }

    @Test
    void filtersSortsAndProjectsNamedFieldsWithCalculatedAliases() throws Exception {
        String rule = """
                TupleList(id, name, salary, department, active, salary * 12 AS annualSalary)
                    -> filter(department = 'IT' and active = true)
                    -> sort(annualSalary DESC, name -> toLowerCase() ASC)
                    -> select(name)
                """;
        assertEquals(List.of("Ahmed", "Hammad"), run(rule, employees));
        assertEquals(List.of(), run(rule, List.of()));
        assertEquals(24500, run("TupleList(name, department, salary) -> filter(department = 'IT')"
                + " -> select(salary) -> sum()", employees));

        org.dvare.expression.Expression copy = rules.compile(rule, Employee.class).getExpression()
                .accept(new org.dvare.expression.BaseExpressionVisitor());
        assertEquals(List.of("Ahmed", "Hammad"), run(copy.toString(), employees));
    }

    @Test
    void supportsNamedAccessOnAssignedRowsAndDirectionOnPrimitiveLists() throws Exception {
        assertEquals("Ahmed", run("""
                def tmp.rows:TupleListType := TupleList(id, name, salary)
                    -> sort(salary);
                def tmp.row:TupleType := tmp.rows -> last();
                IF tmp.row.salary > 9000 THEN tmp.row.name ELSE 'Below threshold' ENDIF
                """, employees));
        assertEquals(List.of(8, 5, 2), run("[5,2,8] -> sort(DESC)", employees));
        assertEquals(List.of(2, 5, 8), run("[5,2,8] -> sort()", employees));
        assertEquals("Hammad", run("toTuple(id, name) -> get('name')", employees));
    }

    @Test
    void rejectsMisspelledAndDuplicateTupleFields() {
        String rule = "TupleList(id, name) -> sort(salary DESC)";
        org.dvare.exceptions.parser.ExpressionParseException error = assertThrows(
                org.dvare.exceptions.parser.ExpressionParseException.class,
                () -> run(rule, employees));
        assertEquals(rule.indexOf("salary"), error.getPosition());
        assertThrows(org.dvare.exceptions.parser.ExpressionParseException.class,
                () -> run("TupleList(id, id)", employees));
        assertThrows(org.dvare.exceptions.parser.ExpressionParseException.class,
                () -> run("TupleList(id) -> first() -> get('salary')", employees));
    }

    @Test
    void keepsNullValuesAndPreservesTieOrderWithExplicitFilterScope() throws Exception {
        List<Employee> rows = List.of(new Employee(1, "Zoe", 100, "IT", true),
                new Employee(2, "Bea", 100, "IT", true),
                new Employee(3, null, 200, "IT", true));
        assertEquals(List.of(3, 1, 2), run("TupleList(id, name, salary)"
                + " -> filter(let item:TupleType | item.salary >= 100)"
                + " -> sort(salary DESC) -> select(id)", rows));
        assertEquals(List.of(2, 1, 3), run("TupleList(id, name) -> sort(name ASC, id DESC)" + " -> select(id)", rows));
        assertNull(run("TupleList(name) -> last() -> get('name')", rows));
        assertEquals(List.of(new Tuple(Map.of("name", "Zoe", "id", 1))),
                run("TupleList(id, name) -> filter(id = 1) -> select(name, id)", rows));
    }

    @Test
    void tupleCallNamesRemainUsableAsExistingFieldNames() throws Exception {
        record Fields(Integer get, Integer select, Integer GetRow, Integer HasRow) {}
        assertEquals(true, rules.evaluate("get = 7 and select = 5", new Fields(7, 5, 3, 2)));
        assertEquals(true, rules.evaluate("GetRow = 3 and 2 = HasRow", new Fields(7, 5, 3, 2)));
        assertEquals(true, rules.evaluate("7 = get", new Fields(7, 5, 3, 2)));
    }

    @Test
    void assignsATupleFieldInsideANestedConditional() throws Exception {
        String rule = """
                def tmp.rows:TupleListType := TupleList(id, name, salary) -> sort(salary DESC);
                def tmp.result:StringType := 'No employee';
                IF tmp.rows -> notEmpty() THEN
                    IF tmp.rows -> first() -> get('salary') > 9000
                    THEN tmp.result := tmp.rows -> first() -> get('name')
                    ELSE tmp.result := 'Below threshold'
                    ENDIF
                ENDIF
                """;
        org.dvare.binding.rule.RuleBinding compiled = rules.compile(rule, Employee.class);
        assertReview(compiled, employees, "Ahmed");
        assertReview(compiled, employees.subList(0, 2), "Below threshold");
        assertReview(compiled, List.of(), "No employee");
    }

    private void assertReview(org.dvare.binding.rule.RuleBinding rule, List<Employee> rows, String expected)
            throws Exception {
        InstancesBinding data = new InstancesBinding();
        data.addInstance("self", rows);
        rules.getEvaluator().aggregate(rule, data);
        assertEquals(expected, ((org.dvare.binding.data.DataRow) data.getInstance("tmp")).getValue("result"));
    }
}
