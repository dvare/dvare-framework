# Call Java functions from rules

Use a [`FunctionBinding`](../src/main/java/org/dvare/binding/function/FunctionBinding.java) to expose a Java method to a rule. The binding supplies the method name, its Java instance or class, and the Dvare types for its parameters and result. Register the binding on the same `RuleConfiguration` you use to parse the rule.

## Register a function already on the classpath

This example registers `shippingFee(Integer)` and compiles `function(shippingFee, units)` once. It runs the same rule against two orders.

| Input | Rule | Result |
| --- | --- | --- |
| Order with 2 units | `function(shippingFee, units)` | `5` |
| Order with 10 units | `function(shippingFee, units)` | `0` |

Save this as `ShippingFeeRules.java` in a project with `org.dvare:dvare-framework:4.0`.

```java
import java.util.List;

import org.dvare.binding.function.FunctionBinding;
import org.dvare.binding.rule.RuleBinding;
import org.dvare.config.RuleConfiguration;
import org.dvare.expression.datatype.DataType;
import org.dvare.expression.datatype.IntegerType;

public class ShippingFeeRules {
    public record Order(Integer units) {}

    public static class ShippingFees {
        public Integer shippingFee(Integer units) {
            return units >= 10 ? 0 : 5;
        }
    }

    public static void main(String[] args) throws Exception {
        run(new ShippingFees());
    }

    public static void run(Object service) throws Exception {
        RuleConfiguration configuration = new RuleConfiguration();
        FunctionBinding function = new FunctionBinding("shippingFee", service, IntegerType.class);
        function.setParameters(List.of(DataType.IntegerType));
        configuration.registerFunction(function);

        RuleBinding rule = configuration.compile("function(shippingFee, units)", Order.class);
        System.out.println(configuration.getEvaluator().evaluate(rule, new Order(2)));  // 5
        System.out.println(configuration.getEvaluator().evaluate(rule, new Order(10))); // 0
    }
}
```

The binding uses `IntegerType.class` for the result and `DataType.IntegerType` for the parameter. The Java method is public, takes an `Integer`, and returns an `Integer`.

## Compile and load the function at runtime

Add [Dynamic Loader 3.3](https://central.sonatype.com/artifact/org.dvare/dynamic-loader/3.3) to the same project as `ShippingFeeRules.java` and run with a JDK so the Java compiler is available. Dynamic Loader is an optional dependency of the application for this example.

```xml
<dependency>
    <groupId>org.dvare</groupId>
    <artifactId>dynamic-loader</artifactId>
    <version>3.3</version>
</dependency>
```

Save the following as `RuntimeShippingFee.java`. It compiles a class from a Java source string, creates an instance of the loaded class, and passes it to the same registration and rule evaluation code above. Running it also prints `5` followed by `0`.

```java
import org.dvare.dynamic.compiler.DynamicCompiler;

public class RuntimeShippingFee {
    public static void main(String[] args) throws Exception {
        String source = """
                public class RuntimeShippingFees {
                    public Integer shippingFee(Integer units) {
                        return units >= 10 ? 0 : 5;
                    }
                }
                """;

        try (DynamicCompiler compiler = new DynamicCompiler()) {
            compiler.addSource("RuntimeShippingFees", source);
            Class<?> serviceClass = compiler.build().get("RuntimeShippingFees");
            Object service = serviceClass.getDeclaredConstructor().newInstance();
            ShippingFeeRules.run(service);
        }
    }
}
```

The compiled class is handed directly to the application by `DynamicCompiler.build()`. The app registers the instance explicitly through `FunctionBinding`, so package scanning is unnecessary. Use trusted Java source because compiled methods run inside the application process with its permissions.
