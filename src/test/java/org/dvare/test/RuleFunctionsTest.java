package org.dvare.test;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.function.FunctionBinding;
import org.dvare.binding.rule.RuleBinding;
import org.dvare.expression.datatype.IntegerType;
import org.dvare.expression.datatype.DataType;
import org.dvare.config.RuleConfiguration;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.BaseExpressionVisitor;
import org.dvare.expression.Expression;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RuleFunctionsTest {
    private final RuleConfiguration rules = new RuleConfiguration();
    public record Order(String code, Integer units) {}
    private final Order order = new Order("A", 3);

    private Object run(String rule) throws Exception {
        Expression expression = rules.compile(rule, Order.class).getExpression();
        InstancesBinding data = new InstancesBinding();
        data.addInstance("self", order);
        Object value = expression.interpret(data).getValue();
        assertEquals(value, rules.evaluate(expression.toString(), order));
        assertEquals(value, expression.accept(new BaseExpressionVisitor()).interpret(data).getValue());
        return value;
    }

    @Test
    void evaluatesTypedFunctionsAndNestedCalls() throws Exception {
        String prefix = "FUNCTION twice(n:IntegerType) n * 2 ENDFUNCTION "
                + "FUNCTION combine(a:IntegerType,b:IntegerType) a + b ENDFUNCTION ";
        assertEquals(13, run(prefix + "combine(twice(units), twice(3) + 1)"));
        assertEquals(9, run(prefix + "units + twice(units)"));
        assertEquals(6, run(prefix + "def result := twice(units); result"));
        assertEquals(7, run("FUNCTION lucky() 7 ENDFUNCTION lucky()"));
    }

    @Test
    void reusesBodiesWithFreshParameters() throws Exception {
        String rule = "FUNCTION fee(n:IntegerType) IF n >= 3 THEN 5 ELSE 10 ENDIF ENDFUNCTION fee(units)";
        Expression parsed = rules.compile(rule, Order.class).getExpression();
        InstancesBinding data = new InstancesBinding();
        data.addInstance("self", order);
        assertEquals(5, parsed.interpret(data).getValue());
        data.addInstance("self", new Order("B", 1));
        assertEquals(10, parsed.interpret(data).getValue());
        assertFalse(rules.getConfigurationRegistry().isOperationSymbol("fee"));
        assertEquals(5, run(rule));
    }

    @Test
    void appliesDecimalDiscountWithoutMixingNumericTypes() throws Exception {
        String rule = """
                FUNCTION discount(amount:DecimalType)
                  IF amount >= ('1000' -> toDecimal())
                  THEN amount * ('0.10' -> toDecimal())
                  ELSE ('0' -> toDecimal()) ENDIF
                ENDFUNCTION
                discount('1200' -> toDecimal())
                """;
        assertEquals(new java.math.BigDecimal("120.00"), run(rule));
    }

    @Test
    void rejectsInvalidDeclarationsAndCalls() {
        for (String rule : List.of("FUNCTION f(x:IntegerType) x ENDFUNCTION f()",
                "FUNCTION f(x:IntegerType) x ENDFUNCTION f('bad')",
                "FUNCTION f(x:IntegerType) f(x) ENDFUNCTION f(1)",
                "FUNCTION f(x:IntegerType) x", "FUNCTION f() 1 ENDFUNCTION",
                "FUNCTION f(x:IntegerType,x:IntegerType) x ENDFUNCTION f(1,2)")) {
            assertThrows(ExpressionParseException.class, () -> rules.compile(rule, Order.class), rule);
        }
    }

    @Test
    void sharesCompiledFunctionsAcrossRulesAndReusesRulesWithDifferentOrders() throws Exception {
        rules.registerFunctions("""
                FUNCTION twice(n:IntegerType) n * 2 ENDFUNCTION
                FUNCTION bonus(n:IntegerType) twice(n) + 1 ENDFUNCTION
                """);
        RuleBinding bonus = rules.compile("bonus(units)", Order.class);
        RuleBinding total = rules.compile("twice(units) + bonus(units)", Order.class);
        assertEquals(7, rules.getEvaluator().evaluate(bonus, order));
        assertEquals(13, rules.getEvaluator().evaluate(total, order));
        assertEquals(3, rules.getEvaluator().evaluate(bonus, new Order("B", 1)));
        assertEquals(5, rules.getEvaluator().evaluate(total, new Order("B", 1)));
        assertEquals(7, run("bonus(units)"));
        assertEquals(7, run("FUNCTION local(x:IntegerType) bonus(x) ENDFUNCTION local(units)"));
        assertThrows(ExpressionParseException.class, () -> rules.compile("local(units)", Order.class));
    }

    @Test
    void keepsLibrariesIndependentAndAllowsLaterRegistrationsToCallEarlierOnes() throws Exception {
        rules.registerFunctions("FUNCTION fee() 4 ENDFUNCTION");
        rules.registerFunctions("FUNCTION totalFee() fee() + 1 ENDFUNCTION");
        RuleConfiguration other = new RuleConfiguration();
        assertThrows(ExpressionParseException.class, () -> other.compile("fee()", Order.class));
        other.registerFunctions("FUNCTION fee() 8 ENDFUNCTION");
        assertEquals(8, other.evaluate("fee()", order));
        assertEquals(5, run("totalFee()"));
        assertEquals(4, run("fee()"));
    }

    @Test
    void rejectsInvalidLibrariesWithoutPublishingPartialDefinitions() throws Exception {
        rules.registerFunctions("FUNCTION fee() 4 ENDFUNCTION");
        String duplicate = "FUNCTION firstFee() 1 ENDFUNCTION FUNCTION fee() 9 ENDFUNCTION";
        ExpressionParseException error = assertThrows(ExpressionParseException.class,
                () -> rules.registerFunctions(duplicate));
        assertEquals(duplicate.indexOf("fee()"), error.getPosition());
        for (String invalid : List.of("", "units", "FUNCTION firstFee() 1 ENDFUNCTION firstFee()",
                "FUNCTION firstFee() firstFee() ENDFUNCTION", "FUNCTION firstFee() 1")) {
            assertThrows(ExpressionParseException.class, () -> rules.registerFunctions(invalid));
        }
        assertFalse(rules.getConfigurationRegistry().isRuleFunction("firstFee"));
        assertThrows(ExpressionParseException.class, () -> rules.compile("FUNCTION fee() 8 ENDFUNCTION fee()", Order.class));
        assertEquals(4, run("fee()"));
    }

    @Test
    void distinguishesRegisteredCallsFromModelFieldsWithTheSameName() throws Exception {
        rules.registerFunctions("FUNCTION units() 2 ENDFUNCTION");
        assertEquals(5, run("units + units()"));
    }

    public static class Pricing {
        /** Return twice the input for direct and legacy invocation tests. */
        public Integer twice(Integer value) {
            return value * 2;
        }

        /** Add two independently evaluated arguments. */
        public Integer combine(Integer a, Integer b) {
            return a + b;
        }

        /** Share a name with the units field to test call syntax. */
        public Integer units() {
            return 2;
        }
    }

    /** Register an integer Java method on this test's configuration. */
    private void registerJava(String name, DataType... parameters) {
        FunctionBinding binding = new FunctionBinding(name, new Pricing(), IntegerType.class);
        binding.setParameters(List.of(parameters));
        rules.registerFunction(binding);
    }

    @Test
    void callsJavaDirectlyAndPreservesBothLegacySpellings() throws Exception {
        registerJava("twice", DataType.IntegerType);
        for (String rule : List.of("twice(units)", "fun(twice, units)", "function(twice, units)")) {
            assertEquals(6, run(rule));
        }
        RuleBinding compiled = rules.compile("twice(units)", Order.class);
        assertEquals("twice(units)", compiled.getExpression().toString());
        assertEquals(6, rules.getEvaluator().evaluate(compiled, order));
        assertEquals(8, rules.getEvaluator().evaluate(compiled, new Order("B", 4)));
        assertEquals(6, run("def result := twice(units); result"));
        assertEquals(Boolean.TRUE, run("6 = twice(units)"));
        assertThrows(ExpressionParseException.class, () -> rules.compile("twice()", Order.class));
        assertThrows(ExpressionParseException.class, () -> rules.compile("twice(1,2)", Order.class));
    }

    @Test
    void mixesJavaAndRuleFunctionsInsideArgumentsAndBodies() throws Exception {
        registerJava("twice", DataType.IntegerType);
        registerJava("combine", DataType.IntegerType, DataType.IntegerType);
        rules.registerFunction("FUNCTION bonus(n:IntegerType) twice(n) + 1 ENDFUNCTION");
        assertEquals(7, run("bonus(units)"));
        assertEquals(14, run("twice(bonus(units))"));
        rules.registerFunction("FUNCTION plus(a:IntegerType,b:IntegerType) combine(a,b) ENDFUNCTION");
        assertEquals(7, run("plus(units, 4)"));
        assertEquals(15, run("combine(bonus(units), twice(units + 1))"));
        assertEquals(13, run("bonus(twice(units))"));
        assertThrows(ExpressionParseException.class, () -> rules.registerFunction("FUNCTION twice() 1 ENDFUNCTION"));
        assertThrows(IllegalArgumentException.class, () -> registerJava("bonus"));
    }

    @Test
    void resolvesJavaCallsAndModelFieldsByParentheses() throws Exception {
        registerJava("units");
        assertEquals(5, run("units + units()"));
        assertEquals(5, run("units() + units"));
        assertEquals(2, run("function(units)"));
    }
}
