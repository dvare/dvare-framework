# Dvare Framework

Dvare is a lightweight Java library for writing and evaluating business rules.<br>
Bind rules to Java objects and functions to validate data and calculate values.

[Repository documentation](docs/) · [Web documentation](https://dvare.github.io/)

## Java example

The rule checks two overlapping pairs of digits in `D845`. The first pair, `84`, must be between 80 and 90. The second, `45`, must be either 45 or 46.

```java
import org.dvare.binding.rule.RuleBinding;
import org.dvare.config.RuleConfiguration;
import org.dvare.expression.Expression;

public class CodeExample {
    public String code = "D845";

    public static void main(String[] args) throws Exception {
        RuleConfiguration config = new RuleConfiguration();
        String rule = "code->substring(2,2)->toInteger() between [80,90] and " +
                      "code->substring(3,2)->toInteger() in [45,46]";

        Expression expression = config.getParser().fromString(rule, CodeExample.class);
        RuleBinding binding = new RuleBinding(expression);
        boolean valid = (Boolean) config.getEvaluator().evaluate(binding, new CodeExample());
        System.out.println(valid); // true
    }
}
```

## Architecture

Dvare parses rules into an expression tree, then evaluates that tree against Java data.

```mermaid
flowchart LR
    A["Rule text + model types"] --> B["Tokenizer and parser"]
    B --> C["RuleBinding with expression tree"]
    C --> D["RuleEvaluator"]
    E["Java object or batch"] --> D
    D --> F["Rule result"]
```

The [architecture guide](docs/architecture.md) explains the design patterns, named contexts, and manual type bindings. Use the [operations by data type](docs/operations-by-type.md) reference to look up rule syntax. See [Reusable functions](docs/reusable-functions.md) to share Java and Dvare functions across rules.

Dvare Framework 4.0 and later releases are developed with AI assistance.

## License

Dvare Framework is released under the [MIT License](LICENSE).
