# Reusable functions

Java functions can be [discovered by package](#register-java-functions-by-package) or [registered individually](#register-a-java-method). You can also [define a function in Dvare](#define-a-function-in-dvare). Use the same `RuleConfiguration` to register functions and compile the rules that call them.

Direct Java calls and Dvare declarations require [framework PR #100](https://github.com/dvare/dvare-framework/pull/100). On 4.0, use `function(shippingFee, units)` or `fun(shippingFee, units)`.

## Register Java functions by package

Pass the package name to `new RuleConfiguration("demo.functions")`. Dvare scans the package at configuration creation, finds classes marked with `@FunctionService` and registers their public `@FunctionMethod` methods. You can skip `FunctionBinding` and individual `registerFunction` calls.

Save this example as `src/main/java/demo/functions/ShippingFees.java` and run `demo.functions.ShippingFees` with Dvare Framework 4.0 or the preview on the classpath.

```java
package demo.functions;

import org.dvare.annotations.FunctionMethod;
import org.dvare.annotations.FunctionService;
import org.dvare.binding.rule.RuleBinding;
import org.dvare.config.RuleConfiguration;
import org.dvare.expression.datatype.DataType;

@FunctionService
public class ShippingFees {
    public record Order(Integer units) {}

    /** Charge 5 for orders below ten units. */
    @FunctionMethod(parameters = {DataType.IntegerType}, returnType = DataType.IntegerType)
    public Integer shippingFee(Integer units) {
        return units >= 10 ? 0 : 5;
    }

    /** Scan the package once and reuse the compiled rule for two orders. */
    public static void main(String[] args) throws Exception {
        RuleConfiguration rules = new RuleConfiguration("demo.functions");
        RuleBinding fee = rules.compile("function(shippingFee, units)", Order.class);
        System.out.println(rules.getEvaluator().evaluate(fee, new Order(2)));  // 5
        System.out.println(rules.getEvaluator().evaluate(fee, new Order(10))); // 0
    }
}
```

| Input | Rule | Output |
| --- | --- | --- |
| `units = 2` | `function(shippingFee, units)` | `5` |
| `units = 10` | `function(shippingFee, units)` | `0` |

With the preview, change the rule to `shippingFee(units)` for the same results. Package registration stays the same.

- To scan multiple packages, pass each name separately, as in `new RuleConfiguration("demo.functions", "demo.pricing")`.
- Match the annotation's parameter types to the Java arguments in order. Give the service a public no-argument constructor. The example uses Java's implicit constructor.
- Use unique method names across services. The scanner keeps the first registration and ignores later overloads.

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

This example runs in one file. Use a JDK with the Java compiler available and add these dependencies to your Maven project. Replace each `latest` placeholder with the corresponding release number from Maven Central for [Dvare Framework](https://central.sonatype.com/artifact/org.dvare/dvare-framework) and [Dynamic Loader](https://central.sonatype.com/artifact/org.dvare/dynamic-loader).

```xml
<dependency>
    <groupId>org.dvare</groupId>
    <artifactId>dvare-framework</artifactId>
    <version>latest</version>
</dependency>
<dependency>
    <groupId>org.dvare</groupId>
    <artifactId>dynamic-loader</artifactId>
    <version>latest</version>
</dependency>
```

Save the code as `RuntimeShippingFee.java` and run its `main` method. Dynamic Loader compiles the shipping service in memory. The `run` method registers that service and evaluates one compiled rule against two orders.

```java
import java.util.List;

import org.dvare.binding.function.FunctionBinding;
import org.dvare.binding.rule.RuleBinding;
import org.dvare.config.RuleConfiguration;
import org.dvare.expression.datatype.DataType;
import org.dvare.expression.datatype.IntegerType;
import org.dvare.dynamic.compiler.DynamicCompiler;

public class RuntimeShippingFee {
    public record Order(Integer units) {}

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
            run(service);
        }
    }

    /** Register the loaded method and calculate shipping for two orders. */
    private static void run(Object service) throws Exception {
        RuleConfiguration rules = new RuleConfiguration();
        FunctionBinding binding = new FunctionBinding("shippingFee", service, IntegerType.class);
        binding.setParameters(List.of(DataType.IntegerType));
        rules.registerFunction(binding);

        RuleBinding fee = rules.compile("function(shippingFee, units)", Order.class);
        System.out.println(rules.getEvaluator().evaluate(fee, new Order(2)));  // 5
        System.out.println(rules.getEvaluator().evaluate(fee, new Order(10))); // 0
    }
}
```

The program prints `5` for two units and `0` for ten units. With the preview framework, you can also compile `shippingFee(units)` directly.

Only compile trusted Java source. The loaded code runs with the application's permissions.
