# Reusable functions

Use `registerFunction` on the same `RuleConfiguration` that compiles your rules. Pass a Dvare declaration or a Java `FunctionBinding`. The rule uses the same call syntax either way.

Direct Java calls and Dvare declarations require [framework PR #100](https://github.com/dvare/dvare-framework/pull/100). On 4.0, register a Java binding and use `function(shippingFee, units)` or `fun(shippingFee, units)`.

## Define a function in Dvare

For an order with an integer `units` field, register the fee calculation once. Compile one rule for the fee and another for the total.

```java
RuleConfiguration rules = new RuleConfiguration();
rules.registerFunction("""
        FUNCTION shippingFee(n:IntegerType)
          IF n >= 10 THEN 0 ELSE 5 ENDIF
        ENDFUNCTION
        """);
RuleBinding fee = rules.compile("shippingFee(units)", Order.class);
RuleBinding total = rules.compile("units * 20 + shippingFee(units)", Order.class);
System.out.println(rules.getEvaluator().evaluate(fee, new Order(2)));     // 5
System.out.println(rules.getEvaluator().evaluate(total, new Order(2)));   // 45
System.out.println(rules.getEvaluator().evaluate(total, new Order(10)));  // 200
```

Each call gets fresh parameter values. Registrations are shared by rules on this configuration. A declaration written inside a rule stays private to that rule.

Use `registerFunctions(String)` for a group of declarations. They can call earlier functions, including Java methods. If one declaration fails, the group is discarded. Recursion and forward references are unsupported.

## Register a Java method

The following program implements the same fee in Java. Choose one implementation per name in each configuration. A [FunctionBinding](../src/main/java/org/dvare/binding/function/FunctionBinding.java) specifies the method name, receiver, return type and parameter types.

| Input | Direct call | Equivalent legacy call | Result |
| --- | --- | --- | --- |
| 2 units | `shippingFee(units)` | `function(shippingFee, units)` | `5` |
| 10 units | `shippingFee(units)` | `fun(shippingFee, units)` | `0` |

Save this as `ShippingFeeRules.java` in a project with the preview framework.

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

        RuleBinding rule = configuration.compile("shippingFee(units)", Order.class);
        System.out.println(configuration.getEvaluator().evaluate(rule, new Order(2)));  // 5
        System.out.println(configuration.getEvaluator().evaluate(rule, new Order(10))); // 0
    }
}
```

The binding uses `IntegerType.class` for the result and `DataType.IntegerType` for the parameter. The Java method is public, takes an `Integer`, and returns an `Integer`.

## Call Java from a Dvare function

After registering the Java binding above, add this inside `run`. With two units, the Java method returns 5 and the Dvare function returns 45.

```java
configuration.registerFunction("""
        FUNCTION orderTotal(n:IntegerType)
          n * 20 + shippingFee(n)
        ENDFUNCTION
        """);
System.out.println(configuration.evaluate("orderTotal(units)", new Order(2))); // 45
```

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
