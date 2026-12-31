# Debugging rules

Use `print` to observe an expression or insert `debug` between operations. Both return the original value. Evaluation happens once, including calls to Java methods. Only executed branches emit events.

| Input | Rule | Observation | Result |
| --- | --- | --- | --- |
| `units = 3` | `print((units + 1) * 2)` | `(units + 1) * 2 = 8` | `8` |
| `units = 3` | `print('Total', units * 2)` | `Total = 6` | `6` |
| `units = 3` | `units -> debug('Quantity')` | `Quantity = 3` | `3` |
| `units = 3` | `units -> debug()` | `units = 3` | `3` |
| `code = null` | `print('Code', code)` | `Code = null` | `null` |

`Print`, `log`, `Log` and `debug` also work as aliases for `print`. A label must be a quoted string.

## Trace a list pipeline

```text
[10,20,30,40,50]
    -> debug('Original')
    -> filter(x > 20)
    -> debug('Filtered')
    -> sum()
    -> debug('Total')
```

| Label | Observed value |
| --- | --- |
| Original | `[10, 20, 30, 40, 50]` |
| Filtered | `[30, 40, 50]` |
| Total | `120` |

The final result is `120`. Removing the three debug calls produces the same result.

## Collect events in Java

Save this example as `DebugOrder.java`. Configure tracing before obtaining the evaluator. Registering a listener on the default configuration enables bounded history.

```java
import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.rule.RuleBinding;
import org.dvare.config.RuleConfiguration;
import org.dvare.debug.DebugEvent;
import org.dvare.evaluator.RuleEvaluator;

public class DebugOrder {
    public record Order(Integer units) {}

    public static void main(String[] args) throws Exception {
        RuleConfiguration rules = new RuleConfiguration();
        rules.setDebugListener(event ->
                System.out.println(event.label() + " = " + event.value()));
        RuleBinding rule = rules.compile(
                "def x := units; print(x); x := 4; print(x)", Order.class);
        RuleEvaluator evaluator = rules.getEvaluator();
        InstancesBinding data = new InstancesBinding();
        data.addInstance("self", new Order(3));
        Object result = evaluator.evaluate(rule, data);
        System.out.println(result); // 4
        for (DebugEvent event : data.getDebugEvents()) {
            System.out.println(event.type() + " at " + event.position());
        }
    }
}
```

The listener sees `x = 3` followed by `x = 4`. The history keeps both events. The legacy `log` row keeps only the last value for each key. Each evaluator run starts fresh. Nested functions and list iterations share the caller's history. Event positions are zero-based character offsets in the rule or registered function declaration.

## Choose an output policy

| Option | Behavior |
| --- | --- |
| `DebugOptions.LEGACY` (default) | Keep the existing `log` row. No event history or SLF4J output from print calls. |
| `DebugOptions.DISABLED` | Evaluate operands without recording values or calling a listener. |
| `DebugOptions.ENABLED` | Keep the log row and up to 1,000 events, 100 items per list and 1,024 characters per string. SLF4J output stays off. |

Use the configured evaluator to apply these settings. Calling `expression.interpret` directly on a fresh binding uses legacy capture.

```java
rules.setDebugOptions(new org.dvare.debug.DebugOptions(
        false, true, java.util.Set.of("Customer"), 100, 5, 80));
```

This disables the legacy row and enables SLF4J at DEBUG for `org.dvare.debug.DebugTrace`. It limits history, listener and logger output to 100 events, with five items per list and 80 characters per string. A trailing `…` indicates truncation. A listener exception does not interrupt evaluation.

For `print('Customer', code)` with `code = 'A12'`, the event shows `***` and the rule still returns `'A12'`. Masking matches exact labels or rendered expressions before recording. It does not track values through later expressions or affect other application loggers. Avoid printing sensitive data elsewhere.
