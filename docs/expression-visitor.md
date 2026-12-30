# Inspect and copy rules with a visitor

A parsed rule contains an expression tree. Calling `accept(visitor)` on a node selects the `visit` method for that node's concrete class. For example, a comparison calls `visit(GreaterThan)` and an integer field calls `visit(IntegerVariable)`.

| API | Role |
| --- | --- |
| [`Expression.accept`](../src/main/java/org/dvare/expression/Expression.java) | Dispatches the visitor to the right method for the node. |
| [`ExpressionVisitor<T>`](../src/main/java/org/dvare/expression/ExpressionVisitor.java) | Defines the visit methods and their return type. |
| [`BaseExpressionVisitor`](../src/main/java/org/dvare/expression/BaseExpressionVisitor.java) | Visits child nodes and returns a copy of the expression tree. Subclasses can inspect or replace selected nodes. |

To copy an expression, use `expression.accept(new BaseExpressionVisitor())`. To collect information while copying, override the relevant visitor method and delegate to `super.visit` to keep the default behavior.

## Collect the integer fields used by a rule

The example records the qualified name of each integer variable visited in `order.units > c.minimumUnits`. It reports `[order.units, c.minimumUnits]`. Evaluating the resulting copy with `order.units = 3` and `c.minimumUnits = 2` returns `true`.

Save this as `InspectRule.java` in a project with `org.dvare:dvare-framework:4.0`.

```java
import java.util.LinkedHashSet;
import java.util.Set;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.binding.rule.RuleBinding;
import org.dvare.config.RuleConfiguration;
import org.dvare.expression.BaseExpressionVisitor;
import org.dvare.expression.Expression;
import org.dvare.expression.veriable.IntegerVariable;

public class InspectRule {
    public record Order(Integer units) {}
    public record Customer(Integer minimumUnits) {}

    private static class IntegerFields extends BaseExpressionVisitor {
        private final Set<String> names = new LinkedHashSet<>();

        @Override
        public Expression visit(IntegerVariable field) {
            names.add(field.getOperandType() + "." + field.getName());
            return super.visit(field);
        }
    }

    public static void main(String[] args) throws Exception {
        RuleConfiguration configuration = new RuleConfiguration();
        ContextsBinding contexts = new ContextsBinding();
        contexts.addContext("order", Order.class);
        contexts.addContext("c", Customer.class);

        String source = "order.units > c.minimumUnits";
        Expression original = configuration.getParser().fromString(source, contexts);
        IntegerFields visitor = new IntegerFields();
        Expression copy = original.accept(visitor);
        System.out.println(visitor.names); // [order.units, c.minimumUnits]

        InstancesBinding data = new InstancesBinding();
        data.addInstance("order", new Order(3));
        data.addInstance("c", new Customer(2));
        System.out.println(configuration.getEvaluator().evaluate(new RuleBinding(copy), data)); // true
    }
}
```

This visitor collects integer fields only. Override other variable visit methods to include other types. The example builds qualified names from the variable's context and field name so the collected names stay explicit regardless of how `toString()` prints the rule.
