package org.dvare.test.list;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.config.RuleConfiguration;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.BaseExpressionVisitor;
import org.dvare.expression.Expression;
import org.dvare.util.Pair;
import org.dvare.util.Triple;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ListWorkflowTest {
    public record Product(String code, String category, Integer price) {}

    private final RuleConfiguration rules = new RuleConfiguration();
    private final List<Product> products = List.of(
            new Product("Z", "book", 30),
            new Product("AA", "game", 20),
            new Product("B", "book", 10),
            new Product("C", "book", 30));

    private Object run(String rule) throws Exception {
        InstancesBinding data = new InstancesBinding();
        data.addInstance("self", products);
        return rules.getEvaluator().evaluate(rules.compile(rule, Product.class), data);
    }

    @Test
    void pairLookupsKeepTheCompleteRowAndItsType() throws Exception {
        String pairs = "PairList(code, price)";
        assertEquals(Pair.of("Z", 30), run(pairs + " -> first()"));
        assertEquals(Pair.of("AA", 20), run(pairs + " -> GetRow(2)"));
        assertEquals(true, run(pairs + " -> HasRow(toPair('AA', 20))"));
        assertEquals(false, run(pairs + " -> hasItem(toPair('AA', 10))"));
        assertEquals(2, run(pairs + " -> itemPosition(toPair('AA', 20))"));
    }

    @Test
    void tripleLookupsKeepTheCompleteRowAfterFiltering() throws Exception {
        String triples = "TripleList(code, category, price) -> filter(let row:TripleType -> getRight() > 10)";
        assertEquals(Triple.of("C", "book", 30), run(triples + " -> last()"));
        assertEquals(true, run(triples + " -> HasRow(toTriple('AA', 'game', 20))"));
        assertEquals(false, run(triples + " -> hasRow(toTriple('B', 'book', 10))"));
        assertEquals(List.of("book", "game", "book"), run(triples + " -> middles()"));
    }

    @Test
    void sortsTripleKeysByValueInsteadOfHashCode() throws Exception {
        String triples = "TripleList(code, category, price) -> sort()";
        assertEquals(List.of("AA", "B", "C", "Z"), run(triples + " -> keys()"));
        assertEquals(List.of(20, 10, 30, 30), run(triples + " -> values()"));
    }

    @Test
    void mapsPairsBeforeCollectingDistinctPrices() throws Exception {
        assertEquals(List.of(30, 20, 10), run("PairList(code, price)"
                + " -> map(let p:PairType -> getValue()) -> distinct()"));
    }

    @Test
    void appliesLogicalExclusionsOnlyToIncludedValues() throws Exception {
        assertEquals(List.of(20), run("TupleList(code, price) -> values(let p:IntegerType >= 20,"
                + " let p:IntegerType = 30 or let p:IntegerType = 10)"));
    }

    @Test
    void predicatesKeepTheOuterVariableWhenTheItemHasTheSameName() throws Exception {
        assertEquals(99, run("def tmp.item:IntegerType := 99; def tmp.n:IntegerType := "
                + "price -> filter(let item:IntegerType > 10) -> size(); tmp.item"));
    }

    @Test
    void tupleFilterCanReadAnOuterThresholdAndAReorderedProjection() throws Exception {
        String rows = "def tmp.minimumPrice:IntegerType := 20; TupleList(code, category, price)"
                + " -> filter(price >= tmp.minimumPrice and category = 'book')"
                + " -> select(price, code) -> sort(code ASC)";
        assertEquals(List.of(30, 30), run(rows + " -> keys()"));
        assertEquals("C,Z", run(rows + " -> values() -> join(',')"));
    }

    @Test
    void lookupsAndFiltersAgreeOnACompoundPredicate() throws Exception {
        String condition = "let p:IntegerType > 10 and let p:IntegerType < 30";
        assertEquals(List.of(20), run("price -> filter(" + condition + ")"));
        assertEquals(20, run("price -> getItem(" + condition + ")"));
        assertEquals(true, run("price -> hasItem(" + condition + ")"));
        assertEquals(2, run("price -> itemPosition(" + condition + ")"));
    }

    @Test
    void acceptsAnAssignedRowOrIndexAsALookupArgument() throws Exception {
        String rule = "def tmp.rows:TupleListType := TupleList(code, price); "
                + "def tmp.i:IntegerType := 2; def tmp.row:TupleType := tmp.rows -> getRow(tmp.i); ";
        assertEquals(true, run(rule + "tmp.rows -> hasRow(tmp.row)"));
        assertEquals(2, run(rule + "tmp.rows -> itemPosition(tmp.row)"));
    }

    @Test
    void noMatchesProduceAnEmptyListAndNoRow() throws Exception {
        for (String list : List.of("PairList(code, price)", "TripleList(code, category, price)",
                "TupleList(code, category, price)")) {
            String empty = list + " -> filter(false)";
            assertEquals(List.of(), run(empty + " -> keys()"));
            assertEquals(List.of(), run(empty + " -> values()"));
            assertEquals(true, run(empty + " -> isEmpty()"));
            assertEquals(false, run(empty + " -> notEmpty()"));
            assertEquals(0, run(empty + " -> size()"));
            assertNull(run(empty + " -> getRow(1)"));
        }
    }

    @Test
    void mapsTupleFieldsAndCalculatedValuesWithBothScopeStyles() throws Exception {
        String input = "TupleList(code, price)";
        assertEquals(List.of("Z", "AA", "B", "C"), run(input + " -> map(code)"));
        assertEquals(List.of(60, 40, 20, 60), run(input + " -> map(price * 2)"));
        assertEquals(List.of(30, 20, 10, 30), run(input + " -> map(let p:TupleType -> get('price'))"));
        assertEquals(List.of(60, 40, 20, 60), run(input + " -> map(let p:TupleType | p.price * 2)"));
        assertEquals("", run(input + " -> filter(false) -> map(code) -> sum()"));
    }

    @Test
    void mapsIntoNewTuplesAndKeepsTheirSchemaThroughAVisitorAndReparse() throws Exception {
        String rule = """
                TupleList(code, price)
                    -> map(let p:TupleType | toTuple(p.code AS sku, p.price * 2 AS total))
                    -> filter(total >= 40) -> sort(total DESC, sku ASC)
                    -> select(sku, total)
                """;
        assertEquals(List.of("C", "Z", "AA"), run(rule + " -> keys()"));
        assertEquals(List.of(60, 60, 40), run(rule + " -> values()"));
        Expression copy = rules.compile(rule, Product.class).getExpression().accept(new BaseExpressionVisitor());
        assertEquals(run(rule), run(copy.toString()));
    }

    @Test
    void mapsNamedRowsToPairsAndTriplesAndBackToColumns() throws Exception {
        String rows = "TupleList(code, category, price)";
        assertEquals(Pair.of("AA", 20), run(rows + " -> map(toPair(code, price)) -> GetRow(2)"));
        assertEquals(List.of("book", "game", "book", "book"),
                run(rows + " -> map(toTriple(code, category, price)) -> middles()"));
        assertEquals(List.of("BOOK", "GAME"), run("TripleList(code, category, price)"
                + " -> map(let t:TripleType -> getMiddle() -> toUpperCase()) -> distinct()"));
        assertEquals(180, run("PairList(code, price) -> map(let p:PairType -> getValue() * 2) -> sum()"));
    }

    @Test
    void filtersProjectedKeysAndValuesInOriginalOrder() throws Exception {
        for (String list : List.of("PairList(code, price)", "TripleList(code, category, price)",
                "TupleList(code, category, price)")) {
            assertEquals(List.of("Z", "B", "C"), run(list + " -> keys(let key:StringType != 'AA')"));
            assertEquals(List.of(30, 30), run(list + " -> values(let amount:IntegerType > 20)"));
            assertEquals(List.of(), run(list + " -> values(false)"));
        }
    }

    @Test
    void filtersAndMapsScalarListsWithParenthesesAndArithmetic() throws Exception {
        assertEquals(List.of(31, 31), run("price -> filter(not (let n:IntegerType <= 20))"
                + " -> map(let n:IntegerType + 1)"));
        assertEquals(List.of(1, 2, 1, 1), run("code -> map(let c:StringType -> length())"));
        assertThrows(InterpretException.class, () -> run("price -> filter(let n:IntegerType + 1)"));
        assertThrows(ExpressionParseException.class, () -> run("price -> map()"));
        assertThrows(ExpressionParseException.class, () -> run("price -> filter(true, false)"));
    }

    @Test
    void sortsPairsAndTriplesByComputedKeysWithoutBreakingTies() throws Exception {
        assertEquals(List.of("B", "AA", "Z", "C"), run("PairList(code, price)"
                + " -> sort(let p:PairType -> getValue()) -> keys()"));
        assertEquals(List.of("Z", "C", "AA", "B"), run("TripleList(code, category, price)"
                + " -> sort(let t:TripleType -> getRight() DESC) -> keys()"));
    }

    @Test
    void rebuildsPairsAndTriplesWithExplicitItemScopes() throws Exception {
        String pairs = "PairList(code, price) -> map(let p:PairType | toPair(p -> getValue(), p -> getKey()))";
        assertEquals(Pair.of(20, "AA"), run(pairs + " -> getRow(2)"));
        String triples = "TripleList(code, category, price)"
                + " -> filter(let t:TripleType | t -> getRight() >= 20)"
                + " -> map(let t:TripleType | toTriple(t -> getRight(), t -> getLeft(), t -> getMiddle()))";
        assertEquals(Triple.of(30, "C", "book"), run(triples + " -> last()"));
        Expression copy = rules.compile(triples, Product.class).getExpression().accept(new BaseExpressionVisitor());
        assertEquals(run(triples), run(copy.toString()));
    }

    @Test
    void preservesNullFieldsAndTheResultTypeOfAnEmptyMapping() throws Exception {
        InstancesBinding data = new InstancesBinding();
        data.addInstance("self", List.of(new Product(null, "book", 10), products.get(0)));
        for (String input : List.of("PairList(code, price)", "TripleList(code, category, price)",
                "TupleList(code, category, price)")) {
            assertEquals(java.util.Arrays.asList(null, "Z"), rules.getEvaluator().evaluate(
                    rules.compile(input + " -> keys()", Product.class), data));
            assertEquals("", run(input + " -> filter(false) -> keys() -> sum()"));
        }
        assertEquals("", run("TupleList(code, price) -> filter(false) -> map(code -> toUpperCase()) -> sum()"));
        assertEquals(java.util.Arrays.asList(null, "Z"), rules.getEvaluator().evaluate(
                rules.compile("TupleList(code, price) -> map(code)", Product.class), data));
    }

    @Test
    void convertsPositionalRowsToNamedTuplesForFilteringAndSorting() throws Exception {
        String pairs = "PairList(code, price) -> map(let p:PairType | "
                + "toTuple(p -> getKey() AS sku, p -> getValue() AS amount))";
        String triples = "TripleList(code, category, price) -> map(let t:TripleType | "
                + "toTuple(t -> getLeft() AS sku, t -> getMiddle() AS kind, t -> getRight() AS amount))";
        for (String rows : List.of(pairs, triples)) {
            assertEquals(List.of("AA", "C", "Z"), run(rows + " -> filter(amount >= 20)"
                    + " -> sort(sku ASC) -> select(sku)"));
        }
        String assigned = "def tmp.products:PairListType := PairList(code, price); tmp.products";
        assertEquals(run(pairs), run(pairs.replace("PairList(code, price)", assigned)));
        assertEquals(70, run(triples + " -> filter(kind = 'book') -> values() -> sum()"));
    }
}
