package org.dvare.test;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.config.RuleConfiguration;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class NullHandlingTest {
    private final RuleConfiguration rules = new RuleConfiguration();

    private Object run(String rule) throws Exception {
        Expression parsed = rules.compile(rule, Input.class).getExpression();
        Object value = parsed.interpret(new InstancesBinding()).getValue();
        Expression printed = rules.compile(parsed.toString(), Input.class).getExpression();
        assertEquals(value, printed.interpret(new InstancesBinding()).getValue());
        return value;
    }

    public record Input(Integer units) {}

    public record Address(String city) {}
    public record Customer(Address address) {}
    public record Order(Customer customer) {}

    @Test
    void navigatesMissingParentsAndReusesCompiledPaths() throws Exception {
        String rule = "customer?.address?.city ?? 'Unknown'";
        Expression parsed = rules.compile(rule, Order.class).getExpression();
        InstancesBinding data = new InstancesBinding();
        for (Expression expression : List.of(parsed, rules.compile(parsed.toString(), Order.class).getExpression())) {
            data.addInstance("self", new Order(new Customer(new Address("Berlin"))));
            assertEquals("Berlin", expression.interpret(data).getValue());
            data.addInstance("self", new Order(null));
            assertEquals("Unknown", expression.interpret(data).getValue());
            data.addInstance("self", new Order(new Customer(null)));
            assertEquals("Unknown", expression.interpret(data).getValue());
        }
        assertThrows(ExpressionParseException.class, () -> rules.compile("customer?.address?.missing", Order.class));
    }

    @Test
    void coalescesLazilyAndKeepsFalseAndZero() throws Exception {
        assertEquals("Default", run("null ?? 'Default'"));
        assertEquals(0, run("0 ?? 1 / 0"));
        assertEquals(false, run("false ?? true"));
        assertEquals(5, run("null ?? null ?? 2 + 3"));
        assertThrows(ExpressionParseException.class, () -> run("null ??"));
    }

    @Test
    void dropsOnlyNullsAndChecksMissingValues() throws Exception {
        assertEquals(List.of(1, 1, 2), run("[1,null,1,2] -> dropNulls()"));
        assertEquals(true, run("isBlank('  ')"));
        assertEquals(true, run("isNull(null)"));
        assertEquals(true, run("isEmpty([])"));
        assertThrows(ExpressionParseException.class, () -> run("[1] -> dropNulls(1)"));
    }
}
