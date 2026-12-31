package org.dvare.parser;

import org.dvare.binding.model.ContextsBinding;
import org.dvare.binding.model.TypeBinding;
import org.dvare.config.ConfigurationRegistry;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.exceptions.parser.IllegalLiteralException;
import org.dvare.expression.BooleanExpression;
import org.dvare.expression.Expression;
import org.dvare.expression.datatype.DataType;
import org.dvare.expression.literal.LiteralType;
import org.dvare.expression.operation.CompositeOperationExpression;
import org.dvare.expression.operation.OperationExpression;
import org.dvare.expression.operation.OperationType;
import org.dvare.expression.operation.utility.BindingOperation;
import org.dvare.expression.veriable.VariableType;
import org.dvare.util.ClassUtils;
import org.dvare.util.DataTypeMapping;
import org.dvare.util.TypeFinder;

import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Stack;

public class ExpressionParser {

    private final ConfigurationRegistry configurationRegistry;

    public ExpressionParser() {
        this(ConfigurationRegistry.INSTANCE);
    }

    public ExpressionParser(ConfigurationRegistry registry) {
        this.configurationRegistry = registry;
    }

    public static TypeBinding translate(String types) {
        TypeBinding typeBinding = new TypeBinding();


        if (types != null) {

            if (types.startsWith("{")) {
                types = types.substring(1);
            }
            if (types.endsWith("}")) {
                types = types.substring(0, types.length() - 1);
            }
            String[] variables = types.split(",");

            for (String variable : variables) {
                if (variable != null && variable.contains(":")) {
                    String[] variableTokens = variable.split(":");
                    String name = variableTokens[0].trim();
                    String type = variableTokens[1].trim();
                    typeBinding.addTypes(name, DataType.valueOf(type));
                }
            }
        }
        return typeBinding;
    }

    public static TypeBinding translate(Map<String, String> types) {
        TypeBinding typeBinding = new TypeBinding();
        for (String name : types.keySet()) {
            DataType dataType = DataType.valueOf(types.get(name));
            typeBinding.addTypes(name, dataType);
        }
        return typeBinding;
    }

    public static TypeBinding translate(Class<?> types) {
        TypeBinding typeBinding = new TypeBinding();


        Field[] fields = ClassUtils.getAllFields(types);
        for (Field field : fields) {
            String type = field.getType().getSimpleName();
            String name = field.getName();
            DataType dataType = DataTypeMapping.getTypeMapping(type);
            if (dataType != null) {
                typeBinding.addTypes(name, dataType);
            } else {


                if (field.getType().equals(List.class)) {
                    Type genericType = field.getGenericType();
                    if (genericType instanceof ParameterizedType) {
                        ParameterizedType parameterizedType = (ParameterizedType) genericType;
                        Class<?> parameterizeClass = (Class<?>) parameterizedType.getActualTypeArguments()[0];

                        dataType = DataTypeMapping.getTypeMapping(parameterizeClass);
                        if (dataType != null) {
                            dataType = DataTypeMapping.getTypeMapping(parameterizeClass.getSimpleName() + "[]");
                            if (dataType != null) {
                                typeBinding.addTypes(name, dataType);
                            }
                        } else {
                            typeBinding.addTypes(name, parameterizeClass);
                        }


                    } else {

                        typeBinding.addTypes(name, field.getType());
                    }

                } else if (!field.getType().isPrimitive() && !field.getType().getName().startsWith("java.")
                        && !java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
                    typeBinding.addTypes(name, field.getType());
                }

            }

        }
        return typeBinding;
    }

    public Expression fromString(String expr, Map<String, String> types) throws ExpressionParseException {
        TypeBinding typeBinding = translate(types);
        return fromString(expr, typeBinding);
    }


    public Expression fromString(String expr, String types) throws ExpressionParseException {
        TypeBinding typeBinding = translate(types);
        return fromString(expr, typeBinding);
    }


    public Expression fromString(String expr, Class<?> type) throws ExpressionParseException {

        TypeBinding typeBinding = translate(type);
        return fromString(expr, typeBinding);
    }


    public Expression fromString(String expr, TypeBinding typeBinding) throws ExpressionParseException {
        ContextsBinding contextsBinding = new ContextsBinding();
        contextsBinding.addContext("self", typeBinding);

        return fromString(expr, contextsBinding);
    }


    /** Parse a complete rule. Error offsets refer to the original, untrimmed input. */
    public Expression fromString(String expr, ContextsBinding contexts) throws ExpressionParseException {
        if (expr == null || expr.isEmpty()) {
            throw new ExpressionParseException("Empty expression").atPosition(0);
        }
        List<Integer> offsets = new ArrayList<>();
        String[] tokens = ExpressionTokenizer.tokenize(expr, offsets, configurationRegistry::isRegisteredFunction);
        offsets.add(expr.length());
        try {
            RuleSyntax.validate(tokens);
            if (tokens.length > 0 && "FUNCTION".equals(tokens[0])) {
                return new FunctionDeclarations(configurationRegistry.child()).parse(tokens, localContexts(contexts, offsets));
            }
            ContextsBinding scope = localContexts(contexts, offsets);
            Expression result = parse(tokens, scope);
            if (scope.getContext(BindingOperation.LOCALS) != null) {
                return new CompositeOperationExpression(List.of(result), true);
            }
            return result;
        } catch (ExpressionParseException error) {
            int index = Math.min(error.tokenIndexOr(0), tokens.length);
            throw error.atPosition(offsets.get(index));
        }
    }

    /** Keep declarations such as def tmp.x local so the same rule can be parsed again. */
    private ContextsBinding localContexts(ContextsBinding source, List<Integer> offsets) {
        ContextsBinding copy = new ContextsBinding(offsets);
        source.getContexts().forEach((name, types) -> copy.addContext(name, new TypeBinding(types)));
        return copy;
    }

    /** Parse an argument using its token offsets relative to the enclosing rule. */
    public Expression parseArgument(String[] tokens, int start, int end, ContextsBinding contexts)
            throws ExpressionParseException {
        try {
            return parse(java.util.Arrays.copyOfRange(tokens, start, end), contexts.argument(start));
        } catch (ExpressionParseException error) {
            throw new ExpressionParseException(error.getMessage(), error).atToken(start + error.tokenIndexOr(0));
        }
    }

    /** Consume the full rule, including a final operator such as a dangling AND. */
    private Expression parse(String[] tokens, ContextsBinding contexts) throws ExpressionParseException {
        try {
            return parseTokens(tokens, contexts);
        } catch (IllegalLiteralException error) {
            throw NameDiagnostics.describe(error, contexts);
        }
    }

    private Expression parseTokens(String[] tokens, ContextsBinding contexts) throws ExpressionParseException {
        if (tokens.length == 1 && ("true".equalsIgnoreCase(tokens[0]) || "false".equalsIgnoreCase(tokens[0]))) {
            return new BooleanExpression(tokens[0].toLowerCase(java.util.Locale.ROOT), Boolean.parseBoolean(tokens[0]));
        }
        // Some operation names can also be field names when they are used without parentheses.
        for (int index = 0; index < tokens.length; index++) {
            String token = tokens[index];
            if (token.contains("?.") && !token.startsWith("'") && !token.startsWith("{")) {
                int separator = token.indexOf("?.");
                String root = token.substring(0, separator);
                if (contexts.getContext(root) != null) {
                    tokens[index] = root + "." + token.substring(separator + 2);
                } else if (!root.contains(".")) {
                    tokens[index] = "self." + token;
                }
            }
            if (index >= 2 && "(".equals(tokens[index - 1])
                    && OperationType.FUNCTION.getTokens().contains(tokens[index - 2])) {
                continue;
            }
            if ((OperationType.isCallOrField(token) || configurationRegistry.isRegisteredFunction(token))
                    && (index + 1 == tokens.length || !"(".equals(tokens[index + 1]))) {
                OperationExpression.TokenType field = OperationExpression.findDataObject(token, contexts);
                if (field.type != null) {
                    tokens[index] = field.type + "." + field.token;
                }
            }
        }
        Stack<Expression> stack = new Stack<>();
        boolean previousOperand = false;
        for (int pos = 0; pos < tokens.length; pos++) {
            String token = tokens[pos];
            OperationExpression operation = configurationRegistry.getOperation(token);
            if (operation != null) {
                previousOperand = false;
                pos = operation.parseAt(tokens, pos, stack, contexts);
                continue;
            }
            if (previousOperand || (pos == tokens.length - 1 && !stack.isEmpty())) {
                throw new ExpressionParseException("Unexpected token " + token).atToken(pos);
            }
            try {
                stack.push(operand(token, contexts));
                previousOperand = true;
            } catch (ExpressionParseException error) {
                throw error.atToken(pos);
            }
        }
        if (stack.empty()) {
            throw new ExpressionParseException("Expected an expression").atToken(tokens.length);
        }
        return stack.size() == 1 ? stack.pop() : new CompositeOperationExpression(stack);
    }

    /** Resolve a variable such as self.price or a literal such as 42. */
    private Expression operand(String token, ContextsBinding contexts) throws ExpressionParseException {
        OperationExpression.TokenType name = OperationExpression.findDataObject(token, contexts);
        if (name.type == null) {
            return LiteralType.getLiteralExpression(token);
        }
        DataType type = TypeFinder.findType(name.token, contexts.getContext(name.type));
        return VariableType.getVariableExpression(name.token, type, name.type, contexts, configurationRegistry);
    }
}
