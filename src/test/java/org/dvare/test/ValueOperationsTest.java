package org.dvare.test;

import org.dvare.config.RuleConfiguration;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.BaseExpressionVisitor;
import org.dvare.expression.Expression;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ValueOperationsTest {
    private final RuleConfiguration config = new RuleConfiguration();

    public static class Order {
        public String code;
        public BigDecimal price = new BigDecimal("0.10");
        public BigDecimal tax = new BigDecimal("0.20");
    }

    private void check(String rule, Object expected) throws Exception {
        Order row = new Order();
        assertEquals(expected, config.evaluate(rule, row), rule);
        Expression parsed = config.compile(rule, Order.class).getExpression();
        Expression copy = parsed.accept(new BaseExpressionVisitor());
        assertEquals(expected, config.evaluate(copy.toString(), row), rule);
    }

    @Test
    void checksNullAndBlankValues() throws Exception {
        check("code -> isNull()", true);
        check("code -> coalesce('unknown')", "unknown");
        check("'  ' -> isBlank()", true);
        check("code -> isBlank()", true);
        check("'' -> coalesce('unknown')", "");
        check("code -> toUpperCase()", null);
    }

    @Test
    void transformsText() throws Exception {
        check("'AbC' -> toUpperCase()", "ABC");
        check("'AbC' -> toLowerCase()", "abc");
        check("'a.b' -> replace('.', '-')", "a-b");
        check("'a.b.' -> split('.')", List.of("a", "b", ""));
        assertThrows(ExpressionParseException.class, () -> config.compile("code -> replace('x')", Order.class));
        assertThrows(InterpretException.class, () -> config.evaluate("'abc' -> split('')", new Order()));
    }

    @Test
    void rejectsInvalidDecimalArithmetic() {
        Order row = new Order();
        assertThrows(InterpretException.class, () -> config.evaluate("price / '0' -> toDecimal()", row));
        assertThrows(ExpressionParseException.class, () -> config.evaluate("price + 1", row));
        assertThrows(ExpressionParseException.class, () -> config.evaluate("1 < price", row));
        assertThrows(InterpretException.class, () -> config.evaluate("'oops' -> toDecimal()", row));
    }

    @Test
    void computesDecimalsWithoutFloatConversion() throws Exception {
        check("price + tax", new BigDecimal("0.30"));
        check("tax - price", new BigDecimal("0.10"));
        check("price * tax", new BigDecimal("0.0200"));
        check("price / tax", new BigDecimal("0.5"));
        check("price < tax", true);
        check("price = '0.100' -> toDecimal()", true);
        check("'1.005' -> toDecimal() -> round(2)", new BigDecimal("1.01"));
        check("'-123456789012345.67' -> toDecimal() -> abs()", new BigDecimal("123456789012345.67"));
        check("-5 -> abs()", 5);
    }
}
