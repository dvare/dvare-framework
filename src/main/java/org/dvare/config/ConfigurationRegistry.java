package org.dvare.config;

import org.dvare.annotations.ClassFinder;
import org.dvare.annotations.Operation;
import org.dvare.binding.function.FunctionBinding;
import org.dvare.expression.operation.OperationExpression;
import org.dvare.expression.RuleProgram.Definition;
import org.dvare.expression.operation.utility.RuleCall;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class ConfigurationRegistry {
    private static final Map<String, Class<? extends OperationExpression>> BUILT_INS = discoverOperations();

    public static final ConfigurationRegistry INSTANCE = new ConfigurationRegistry();

    private final Map<String, FunctionBinding> functions = new ConcurrentHashMap<>();
    private final Map<String, Class<? extends OperationExpression>> operations = new ConcurrentHashMap<>(BUILT_INS);

    private final Map<String, Definition> definitions = new HashMap<>();

    /** Compile declarations in a private registry so names never leak to other rules. */
    public ConfigurationRegistry child() {
        ConfigurationRegistry child = new ConfigurationRegistry();
        child.operations.putAll(operations);
        child.functions.putAll(functions);
        child.definitions.putAll(definitions);
        return child;
    }

    public void define(Definition definition) {
        definitions.put(definition.name(), definition);
    }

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

    public boolean isOperationSymbol(String symbol) {
        return operations.containsKey(symbol) || definitions.containsKey(symbol);
    }

    public OperationExpression getOperation(String symbol) {
        Definition definition = definitions.get(symbol);
        if (definition != null) {
            RuleCall call = new RuleCall(definition);
            call.setConfigurationRegistry(this);
            return call;
        }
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
