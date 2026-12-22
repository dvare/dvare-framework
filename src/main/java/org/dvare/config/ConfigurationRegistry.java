package org.dvare.config;

import org.dvare.annotations.ClassFinder;
import org.dvare.annotations.Operation;
import org.dvare.binding.function.FunctionBinding;
import org.dvare.expression.operation.OperationExpression;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Each configuration owns its registrations. Only the built-in operation classes are shared. */
public final class ConfigurationRegistry {
    private static final Map<String, Class<? extends OperationExpression>> BUILT_INS = discoverOperations();

    /** Default for callers constructing a parser or an operation directly. */
    public static final ConfigurationRegistry INSTANCE = new ConfigurationRegistry();

    private final Map<String, FunctionBinding> functions = new ConcurrentHashMap<>();
    private final Map<String, Class<? extends OperationExpression>> operations = new ConcurrentHashMap<>(BUILT_INS);

    /** Discover built-ins once, e.g. both "and" and "&&" resolve to the same class. */
    private static Map<String, Class<? extends OperationExpression>> discoverOperations() {
        Map<String, Class<? extends OperationExpression>> result = new HashMap<>();
        String packageName = OperationExpression.class.getPackageName();
        for (Class<?> type : ClassFinder.findAnnotated(packageName, Operation.class)) {
            Operation annotation = type.getAnnotation(Operation.class);
            for (String symbol : annotation.type().getTokens()) {
                result.putIfAbsent(symbol, type.asSubclass(OperationExpression.class));
            }
        }
        return Map.copyOf(result);
    }

    public List<String> tokens() {
        return new ArrayList<>(operations.keySet());
    }

    public void registerOperation(Class<? extends OperationExpression> op, List<String> symbols) {
        for (String symbol : symbols) {
            operations.putIfAbsent(symbol, op);
        }
    }

    public void registerFunction(FunctionBinding binding) {
        functions.put(binding.getMethodName(), binding.copy());
    }

    public OperationExpression getOperation(String symbol) {
        Class<? extends OperationExpression> type = operations.get(symbol);
        if (type == null) {
            return null;
        }
        try {
            OperationExpression operation = type.getDeclaredConstructor().newInstance();
            operation.setConfigurationRegistry(this);
            return operation;
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("Cannot create operation " + symbol, error);
        }
    }

    public FunctionBinding getFunction(String name) {
        FunctionBinding binding = functions.get(name);
        return binding == null ? null : binding.copy();
    }

    public List<String> getFunctionNames() {
        return new ArrayList<>(functions.keySet());
    }
}
