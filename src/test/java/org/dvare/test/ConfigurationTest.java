package org.dvare.test;

import org.dvare.binding.function.FunctionBinding;
import org.dvare.binding.rule.RuleBinding;
import org.dvare.config.RuleConfiguration;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.BaseExpressionVisitor;
import org.dvare.expression.Expression;
import org.dvare.expression.datatype.DataType;
import org.dvare.expression.datatype.IntegerType;
import org.dvare.test.dataobjects.ListTestModel;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;

public class ConfigurationTest {
    private final RuleConfiguration config = new RuleConfiguration();

    /** Set up a row containing a code such as A12. */
    private ListTestModel row(String code) {
        ListTestModel row = new ListTestModel();
        row.setVariable1(code);
        return row;
    }

    @Test
    void isolatesRegisteredFunctionsAndCopiesParameterTypes() throws Exception {
        RuleConfiguration other = new RuleConfiguration();
        FunctionBinding binding = new FunctionBinding("offset", new Offset(5), IntegerType.class);
        binding.setParameters(new ArrayList<>(List.of(DataType.IntegerType)));
        config.registerFunction(binding);
        assertNull(other.getConfigurationRegistry().getFunction("offset"));
        binding.setFunctionInstance(new Offset(10));
        other.registerFunction(binding);
        binding.getParameters().clear();
        String rule = "IF true THEN function(offset, 1) ELSE 0 ENDIF";
        assertEquals(6, config.evaluate(rule, row("A")));
        assertEquals(11, other.evaluate(rule, row("A")));
        RuleBinding dynamic = config.compile("function(Variable1, 1)", ListTestModel.class);
        Expression copy = dynamic.getExpression().accept(new BaseExpressionVisitor());
        assertEquals(6, config.getEvaluator().evaluate(new RuleBinding(copy), row("offset")));
        assertThrows(InterpretException.class, () -> config.evaluate("function(offset)", row("A")));
    }

    @Test
    void isolatesDiscoveredFunctions() {
        RuleConfiguration services = new RuleConfiguration("org.dvare.util");
        assertNotNull(services.getConfigurationRegistry().getFunction("addFiveFunction"));
        assertNull(config.getConfigurationRegistry().getFunction("addFiveFunction"));
    }

    @Test
    void joinsListsAndReparsesVisitorCopies() throws Exception {
        String rule = "['A12','B34','C56'] -> join(', ')";
        Expression expression = config.compile(rule, ListTestModel.class).getExpression();
        Expression copy = expression.accept(new BaseExpressionVisitor());
        assertEquals("A12, B34, C56", config.evaluate(copy.toString(), row("A")));
        assertEquals("AB", config.evaluate("['A','B'] -> join()", row("A")));
        assertEquals("", config.evaluate("[] -> join('-')", row("A")));
        assertThrows(ExpressionParseException.class, () -> config.evaluate("[1] -> join('a','b')", row("A")));
        assertThrows(InterpretException.class, () -> config.evaluate("[1] -> join(2)", row("A")));
        RuleBinding batch = config.compile("Variable1 -> join('-')", ListTestModel.class);
        assertEquals("A-C", config.getEvaluator().evaluate(batch, List.of(row("A"), row(null), row("C"))));
    }

    @Test
    void resetsSumsForRepeatedListEvaluation() throws Exception {
        RuleBinding rule = config.compile("[1,2,3] -> sum()", ListTestModel.class);
        assertEquals(6, config.getEvaluator().evaluate(rule, row("A")));
        assertEquals(6, config.getEvaluator().evaluate(rule, row("B")));
        assertEquals(0, config.evaluate("[] -> sum()", row("A")));
        assertEquals(3.5f, config.evaluate("[1.0,2.5] -> sum()", row("A")));
    }

    @Test
    void doesNotKeepThePreviousReceiver() throws Exception {
        RuleBinding rule = config.compile("invoke(Variable1#substring, 0, 2)", ListTestModel.class);
        assertEquals("AB", config.getEvaluator().evaluate(rule, row("ABC")));
        assertNull(config.getEvaluator().evaluate(rule, row(null)));
        assertEquals("XY", config.getEvaluator().evaluate(rule, row("XYZ")));
    }

    @Test
    void evaluatesOneCompiledRuleAcrossThreads() throws Exception {
        RuleBinding rule = config.compile("invoke(Variable1#substring, 0, 3)", ListTestModel.class);
        ExecutorService workers = Executors.newFixedThreadPool(4);
        try {
            List<Future<Object>> results = new ArrayList<>();
            for (int i = 100; i < 200; i++) {
                ListTestModel input = row(i + "abc");
                results.add(workers.submit(() -> config.getEvaluator().evaluate(rule, input)));
            }
            for (int i = 0; i < results.size(); i++) {
                assertEquals(String.valueOf(i + 100), results.get(i).get());
            }
        } finally {
            workers.shutdownNow();
        }
    }

    public static class Offset {
        private final int amount;

        Offset(int amount) {
            this.amount = amount;
        }

        /** Add a configuration-specific offset, e.g. 1 + 5. */
        public Integer offset(Integer input) {
            return input + amount;
        }
    }
}
