package org.dvare.expression.operation.utility;

import org.dvare.annotations.Operation;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.function.FunctionBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.FunctionExpression;
import org.dvare.expression.datatype.DataType;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.operation.OperationExpression;
import org.dvare.expression.operation.OperationType;
import org.dvare.expression.literal.NullLiteral;
import org.dvare.util.ClassUtils;
import org.dvare.util.DataTypeMapping;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Stack;

/**
 * @author Muhammad Hammad
 * @since 2016-06-30
 */
@Operation(type = OperationType.INVOKE)
public class Invoke extends Function {
    private static final Logger logger = LoggerFactory.getLogger(Invoke.class);


    public Invoke() {
        super(OperationType.INVOKE);
    }


    @Override
    public Integer parse(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts) throws ExpressionParseException {

        pos = findNextExpression(tokens, pos + 1, stack, contexts);


        if (logger.isDebugEnabled()) {

            logger.debug("OperationExpression Call Expression : {}", getClass().getSimpleName());

        }
        stack.push(this);
        return pos;
    }


    @Override
    public Integer findNextExpression(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts) throws ExpressionParseException {


        Stack<Expression> localStack = new Stack<>();

        for (; pos < tokens.length; pos++) {
            String token = tokens[pos];

            OperationExpression op = configurationRegistry.getOperation(token);

            if (token.contains("#")) {

                String[] parts = token.split("#");
                String variable = parts[0];

                rightOperand = buildExpression(variable, contexts, pos, tokens);

                String functionName = parts[1];

                FunctionBinding functionBinding = new FunctionBinding(functionName, null, null, null, null);
                leftOperand = new FunctionExpression(functionName, functionBinding);


            } else if (op != null) {

                if (op.getClass().equals(RightPriority.class)) {


                    List<Expression> expressions = new ArrayList<>(localStack);

                    if (leftOperand != null) {
                        FunctionExpression functionExpression = (FunctionExpression) leftOperand;
                        List<Expression> parameters = new ArrayList<>(expressions);
                        functionExpression.setParameters(parameters);
                    } else {
                        throw new ExpressionParseException("Function Name not Found");
                    }

                    return pos;
                } else if (!op.getClass().equals(LeftPriority.class)) {
                    pos = op.parseAt(tokens, pos, localStack, contexts);
                }
            } else {


                localStack.add(buildExpression(token, contexts, pos, tokens));

            }
        }

        throw new ExpressionParseException("Function Closing Bracket Not Found");
    }


    @Override
    public LiteralExpression<?> interpret(InstancesBinding instancesBinding) throws InterpretException {
        Object value = rightOperand.interpret(instancesBinding).getValue();
        if (value == null) {
            return new NullLiteral<>();
        }

        FunctionExpression call = (FunctionExpression) leftOperand;
        FunctionBinding binding = call.getBinding().copy();
        binding.setFunctionClass(value.getClass());
        binding.setFunctionInstance(value);

        List<Expression> arguments = call.getParameters();
        Class<?>[] types = new Class<?>[arguments.size()];
        Object[] values = new Object[arguments.size()];
        for (int i = 0; i < arguments.size(); i++) {
            Object argument = arguments.get(i).interpret(instancesBinding).getValue();
            if (argument == null) {
                throw new InterpretException("Cannot infer the type of a null argument to " + binding.getMethodName());
            }
            types[i] = argument.getClass();
            values[i] = argument;
        }

        Method method = resolveMethod(value.getClass(), binding.getMethodName(), types);
        DataType returnType = DataTypeMapping.getTypeMapping(method.getReturnType());
        if (returnType == null && method.getReturnType() != void.class) {
            throw new InterpretException("Unsupported return type for " + method.getName());
        }
        if (returnType != null) {
            binding.setReturnType(DataTypeMapping.getDataTypeClass(returnType));
        }
        return invokeFunction(binding, types, values);
    }

    /** Match boxed arguments first, then try primitive types as in String.substring(int, int). */
    private Method resolveMethod(Class<?> receiver, String name, Class<?>[] types) throws InterpretException {
        Method method = ClassUtils.getAccessibleMethod(receiver, name, types);
        if (method == null) {
            try {
                method = ClassUtils.getAccessibleMethod(receiver, name, castParams(types));
            } catch (IllegalAccessException error) {
                throw new InterpretException("Cannot resolve " + name, error);
            }
        }
        if (method == null) {
            throw new InterpretException("No matching method " + name + " on " + receiver.getName());
        }
        return method;
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> v) {
        return v.visit(this);
    }

}