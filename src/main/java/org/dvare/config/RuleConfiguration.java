package org.dvare.config;

import org.dvare.binding.function.FunctionBinding;
import org.dvare.binding.rule.RuleBinding;
import org.dvare.evaluator.RuleEvaluator;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.parser.ExpressionParser;

public class RuleConfiguration {
    private final ConfigurationRegistry configurationRegistry = new ConfigurationRegistry();
    private final ExpressionParser expressionParser = new ExpressionParser(configurationRegistry);

    public RuleConfiguration(String... functionBasePackages) {
        new RuleConfigurationProvider(configurationRegistry, functionBasePackages).init();
    }

    public RuleBinding compile(String rule, Class<?> model) throws ExpressionParseException {
        RuleBinding binding = new RuleBinding(expressionParser.fromString(rule, model));
        binding.setRawExpression(rule);
        return binding;
    }

    public Object evaluate(String rule, Object model) throws ExpressionParseException, InterpretException {
        return getEvaluator().evaluate(compile(rule, model.getClass()), model);
    }

    public RuleEvaluator getEvaluator() {
        return new RuleEvaluator();
    }

    public ExpressionParser getParser() {
        return expressionParser;
    }

    /** Register a Java method for direct calls such as twice(units) and legacy function(twice, units). */
    public void registerFunction(FunctionBinding binding) {
        configurationRegistry.registerFunction(binding);
    }

    /** Register a rule function such as FUNCTION twice(n:IntegerType) n * 2 ENDFUNCTION. */
    public void registerFunction(String declaration) throws ExpressionParseException {
        registerFunctions(declaration);
    }

    /**
     * Compile one or more FUNCTION declarations once for all rules using this configuration.
     * For example, register "FUNCTION twice(n:IntegerType) n * 2 ENDFUNCTION" and call "twice(units)".
     */
    public void registerFunctions(String declarations) throws ExpressionParseException {
        configurationRegistry.registerFunctions(declarations);
    }

    public ConfigurationRegistry getConfigurationRegistry() {
        return configurationRegistry;
    }
}
