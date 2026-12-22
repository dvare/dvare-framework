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

    /** Compile a rule such as "units > 0" once for repeated evaluation against orders. */
    public RuleBinding compile(String rule, Class<?> model) throws ExpressionParseException {
        RuleBinding binding = new RuleBinding(expressionParser.fromString(rule, model));
        binding.setRawExpression(rule);
        return binding;
    }

    /** Evaluate a rule directly, e.g. config.evaluate("units > 0", order). */
    public Object evaluate(String rule, Object model) throws ExpressionParseException, InterpretException {
        return getEvaluator().evaluate(compile(rule, model.getClass()), model);
    }

    public RuleEvaluator getEvaluator() {
        return new RuleEvaluator();
    }

    public ExpressionParser getParser() {
        return expressionParser;
    }

    public void registerFunction(FunctionBinding binding) {
        configurationRegistry.registerFunction(binding);
    }

    public ConfigurationRegistry getConfigurationRegistry() {
        return configurationRegistry;
    }
}
