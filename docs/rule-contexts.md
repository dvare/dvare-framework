# Rule contexts

`self` is the default name for an object passed to `RuleConfiguration.compile`. With a single `self` context, `units` and `self.units` refer to the same property. Printing the rule uses `units` when the short name can be parsed as a field. A property named `size` prints as `self.size` because `size` is also an operation.

Use `ContextsBinding` to describe multiple inputs. The names in `InstancesBinding` must match the names in `ContextsBinding`.

```java
import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.binding.rule.RuleBinding;
import org.dvare.config.RuleConfiguration;

public class OrderValidation {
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

The printed rule keeps both prefixes so that `order.units` and `c.units` refer to different objects. If you bind the order under `self`, write `self.units > c.units and c.tier = 'gold'`.

To validate a batch, bind `order` to a list of orders and use `allMatch(order, row | row.units > c.units)`. With order quantities `[3, 5]`, a customer threshold of `2` returns `true` and a threshold of `4` returns `false`.
