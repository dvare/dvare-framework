package org.dvare.test;

import org.dvare.binding.data.InstancesBinding;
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
}
