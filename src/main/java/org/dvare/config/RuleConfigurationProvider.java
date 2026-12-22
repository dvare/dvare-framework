package org.dvare.config;


import org.dvare.annotations.ClassFinder;
import org.dvare.annotations.FunctionMethod;
import org.dvare.annotations.FunctionService;
import org.dvare.binding.function.FunctionBinding;
import org.dvare.expression.datatype.DataType;
import org.dvare.expression.datatype.DataTypeExpression;
import org.dvare.util.DataTypeMapping;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

/**
 * @author Muhammad Hammad
 * @since 2016-06-30
 */
public class RuleConfigurationProvider {
    private static final Logger logger = LoggerFactory.getLogger(RuleConfigurationProvider.class);
    private final String[] functionBasePackages;
    public ConfigurationRegistry configurationRegistry;

    public RuleConfigurationProvider(String[] functionBasePackages) {
        this(ConfigurationRegistry.INSTANCE, functionBasePackages);
    }

    /** Discover annotated functions for just one configuration, e.g. an order service. */
    RuleConfigurationProvider(ConfigurationRegistry registry, String[] functionBasePackages) {
        this.configurationRegistry = registry;
        this.functionBasePackages = functionBasePackages;
    }

    public void init() {
        functionInit();
    }

    private void functionInit() {
        if (functionBasePackages != null) {
            for (String functionPackage : functionBasePackages) {
                List<Class<?>> classes = ClassFinder.findAnnotated(functionPackage, FunctionService.class);
                for (Class<?> _class : classes) {
                    for (Method method : _class.getMethods()) {
                        if (method.isAnnotationPresent(FunctionMethod.class)) {
                            String functionName = method.getName();
                            FunctionMethod functionMethod = method.getAnnotation(FunctionMethod.class);
                            DataType returnType = functionMethod.returnType();
                            DataType[] parameters = functionMethod.parameters();
                            Class<? extends DataTypeExpression> returnTypeExpression = DataTypeMapping.getDataTypeClass(returnType);
                            FunctionBinding functionBinding = new FunctionBinding(functionName, _class, returnTypeExpression);
                            functionBinding.setParameters(Arrays.asList(parameters));
                            if (configurationRegistry.getFunction(functionBinding.getMethodName()) == null) {
                                configurationRegistry.registerFunction(functionBinding);
                            } else {
                                logger.error("Overloaded Function Method \"" + functionBinding.getMethodName() + "\" with params " + functionBinding.getParameters() + " Ignored.");
                            }


                        }
                    }
                }
            }
        }
    }
}
