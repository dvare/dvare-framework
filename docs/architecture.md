# Dvare Framework architecture

Dvare is a Java rule engine with two stages. It parses rule text into an expression tree using the model types that are in scope. It then evaluates that tree against the Java objects or records supplied for a particular run.

```mermaid
flowchart TD
    Text["Rule text"] --> Tokens["ExpressionTokenizer"]
    Tokens --> Parser["ExpressionParser"]
    Types["ContextsBinding<br/>Context name → TypeBinding"] --> Parser
    Registry["ConfigurationRegistry<br/>Operation tokens and registered functions"] --> Parser
    Parser --> Binding["RuleBinding<br/>Expression tree"]
    Binding --> Evaluator["RuleEvaluator"]
    Values["InstancesBinding<br/>Context name → object, row, or batch"] --> Evaluator
    Evaluator --> Result["Rule result"]
```

## Components and design patterns

| Component | Responsibility |
| --- | --- |
| [`RuleConfiguration`](../src/main/java/org/dvare/config/RuleConfiguration.java) | Provides the parser and evaluator, owns a registry, and offers a convenience method for compiling against a single Java class. |
| [`parser`](../src/main/java/org/dvare/parser) | Tokenizes the rule, checks syntax, resolves fields and operations, and constructs an expression tree. Parse errors can report a position in the original rule. |
| [`ConfigurationRegistry`](../src/main/java/org/dvare/config/ConfigurationRegistry.java) | Resolves operation names and aliases to classes and resolves registered Java and Dvare functions. |
| [`expression`](../src/main/java/org/dvare/expression) | Holds tree nodes for literals, variables, and operations. Nodes represent evaluation behavior for comparisons, arithmetic, list pipelines, and other rules. |
| [`binding`](../src/main/java/org/dvare/binding) | Holds field definitions, runtime inputs, function bindings, and the parsed rule. |
| [`RuleEvaluator`](../src/main/java/org/dvare/evaluator/RuleEvaluator.java) | Interprets the expression in a `RuleBinding` against an `InstancesBinding`. Use `evaluate` for the result or `aggregate` for the bindings after rule assignments. |

The **Interpreter** pattern is implemented by the expression nodes. Each node implements `interpret` and uses its operands to produce a value. The **Visitor** pattern is a separate entry point. Expression nodes expose `accept`, which dispatches to an `ExpressionVisitor`. For example, `BaseExpressionVisitor` copies a parsed tree.

## Contexts, types, and runtime data

A context name identifies one input to a rule. Before parsing, `ContextsBinding` associates each name with a `TypeBinding` that describes its fields. During evaluation, `InstancesBinding` associates the same name with actual data.

| Phase | Example for the `order` context |
| --- | --- |
| Parse | `order.units` is declared as `IntegerType`. |
| Evaluate | The `order` input has a `units` value of `3`. |

### Default context and rule reuse

The single-class convenience methods use the default context `self`. In this example `units` and `self.units` refer to the same field. Compile once and pass a different `Order` to each evaluation.

```java
import org.dvare.binding.rule.RuleBinding;
import org.dvare.config.RuleConfiguration;

public class ReuseRule {
    public record Order(Integer units) {}

    public static void main(String[] args) throws Exception {
        RuleConfiguration configuration = new RuleConfiguration();
        RuleBinding rule = configuration.compile("units >= 2", Order.class);

        System.out.println(configuration.getEvaluator().evaluate(rule, new Order(3))); // true
        System.out.println(configuration.getEvaluator().evaluate(rule, new Order(1))); // false
    }
}
```

### Map several Java classes

Register each class under a name such as `order` or `c`. The parser derives supported field types from each class. Qualify field references when multiple contexts are in scope, especially when the classes share field names such as `units`.

```java
import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.binding.rule.RuleBinding;
import org.dvare.config.RuleConfiguration;

public class NamedContexts {
    public record Order(Integer units) {}
    public record Customer(Integer units, String tier) {}

    public static void main(String[] args) throws Exception {
        RuleConfiguration configuration = new RuleConfiguration();
        ContextsBinding contexts = new ContextsBinding();
        contexts.addContext("order", Order.class);
        contexts.addContext("c", Customer.class);

        String source = "order.units > c.units and c.tier = 'gold'";
        RuleBinding rule = new RuleBinding(configuration.getParser().fromString(source, contexts));

        InstancesBinding data = new InstancesBinding();
        data.addInstance("order", new Order(3));
        data.addInstance("c", new Customer(2, "gold"));
        System.out.println(configuration.getEvaluator().evaluate(rule, data)); // true

        data.addInstance("c", new Customer(4, "gold"));
        System.out.println(configuration.getEvaluator().evaluate(rule, data)); // false
    }
}
```

The context names in the rule, type binding, and instance binding must agree. For example, naming the order context `self` in both bindings would make the qualified reference `self.units` alongside `c.units`. See [Rule contexts](rule-contexts.md) for a batch example.

### Define field types manually

For input data stored in a `DataRow`, declare each field with a `DataType` value. This tells the parser what each field means before any values are provided. You can mix explicit field definitions with class mappings in the same `ContextsBinding`.

```java
import java.util.Map;

import org.dvare.binding.data.DataRow;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.binding.model.TypeBinding;
import org.dvare.binding.rule.RuleBinding;
import org.dvare.config.RuleConfiguration;
import org.dvare.expression.datatype.DataType;

public class ManualTypes {
    public record Order(Integer units) {}

    public static void main(String[] args) throws Exception {
        RuleConfiguration configuration = new RuleConfiguration();
        TypeBinding limits = new TypeBinding();
        limits.addTypes("minimumUnits", DataType.IntegerType);
        limits.addTypes("enabled", DataType.BooleanType);

        ContextsBinding contexts = new ContextsBinding();
        contexts.addContext("order", Order.class);
        contexts.addContext("limits", limits);

        String source = "limits.enabled and order.units >= limits.minimumUnits";
        RuleBinding rule = new RuleBinding(configuration.getParser().fromString(source, contexts));

        InstancesBinding data = new InstancesBinding();
        data.addInstance("order", new Order(3));
        data.addInstance("limits", new DataRow(Map.of("minimumUnits", 2, "enabled", true)));
        System.out.println(configuration.getEvaluator().evaluate(rule, data)); // true

        data.addInstance("limits", new DataRow(Map.of("minimumUnits", 4, "enabled", true)));
        System.out.println(configuration.getEvaluator().evaluate(rule, data)); // false
    }
}
```

For a compact schema, `ContextsBinding.addContext` also accepts a string such as `"minimumUnits:IntegerType, enabled:BooleanType"` or a `Map<String, String>` with the exact `DataType` names as values. For a single manually defined `self` context, pass a `TypeBinding` directly to `configuration.getParser().fromString(source, types)` and evaluate the returned expression through a `RuleBinding`.

## Related guides

- [Find operations by data type](operations-by-type.md)
- [Inspect and copy rules with a visitor](expression-visitor.md)
- [Reuse Dvare and Java functions across rules](reusable-functions.md)
- [Language reference](https://dvare.github.io/#type-operations)
