package org.dvare.expression.operation;

import org.dvare.annotations.Operation;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.binding.model.TypeBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.datatype.DataType;
import org.dvare.expression.datatype.DataTypeExpression;
import org.dvare.expression.literal.ListLiteral;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.literal.LiteralType;
import org.dvare.expression.veriable.VariableExpression;
import org.dvare.expression.veriable.VariableType;
import org.dvare.util.TypeFinder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Stack;

/**
 * @author Muhammad Hammad
 * @since 2016-06-30
 */
@Operation(type = OperationType.LIST_START)
public class ListLiteralOperationExpression extends OperationExpression {
    protected static Logger logger = LoggerFactory.getLogger(ListLiteralOperationExpression.class);

    protected List<Expression> rightOperand = new ArrayList<>();

    public ListLiteralOperationExpression() {
        super(OperationType.LIST_START);
    }


    @Override
    public Integer parse(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts) throws ExpressionParseException {

        int depth = 1;
        int newPos = pos;
        while (depth > 0) {
            if (++newPos >= tokens.length) {
                throw new ExpressionParseException("Array closing bracket not found").atToken(pos);
            }
            if ("[".equals(tokens[newPos])) {
                depth++;
            } else if ("]".equals(tokens[newPos])) {
                depth--;
            }
        }
        String[] values = java.util.Arrays.copyOfRange(tokens, pos + 1, newPos);
        Stack<Expression> localStack = new Stack<>();

        for (int i = 0; i < values.length; i++) {
            String token = values[i];


            TokenType tokenType = findDataObject(token, contexts);


            Expression expression;
            OperationExpression op = configurationRegistry.getOperation(token);
            if (op != null) {


                i = op.parse(values, i, localStack, contexts);

                expression = localStack.pop();

            } else if (tokenType.type != null && contexts.getContext(tokenType.type) != null && TypeFinder.findType(tokenType.token, contexts.getContext(tokenType.type)) != null) {
                TypeBinding typeBinding = contexts.getContext(tokenType.type);
                DataType variableType = TypeFinder.findType(tokenType.token, typeBinding);
                expression = VariableType.getVariableExpression(tokenType.token, variableType, tokenType.type,
                        contexts, configurationRegistry);
            } else {
                expression = LiteralType.getLiteralExpression(tokenType.token, pos, tokens);

            }


            localStack.push(expression);


        }

        rightOperand.addAll(localStack);


        stack.push(this);

        return newPos;
    }


    @Override
    public Integer findNextExpression(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts) throws ExpressionParseException {
        return pos;
    }


    @Override
    public LiteralExpression<?> interpret(InstancesBinding instancesBinding) throws InterpretException {
        Class<? extends DataTypeExpression> dataType = null;
        List<Object> values = new ArrayList<>();
        for (Expression expression : rightOperand) {

            if (expression instanceof OperationExpression) {
                OperationExpression operationExpression = (OperationExpression) expression;

                LiteralExpression<?> literalExpression = operationExpression.interpret(instancesBinding);

                if (literalExpression != null) {

                    if (expression instanceof ListLiteralOperationExpression) {
                        values.add(literalExpression.getValue());
                    } else if (literalExpression instanceof ListLiteral) {
                        values.addAll(((ListLiteral) literalExpression).getValue());
                    } else {
                        values.add(literalExpression.getValue());
                    }

                    if (dataType == null || toDataType(dataType).equals(DataType.NullType)) {
                        dataType = literalExpression.getType();
                    }
                }


            } else if (expression instanceof VariableExpression) {
                VariableExpression<?> variableExpression = (VariableExpression<?>) expression;
                LiteralExpression<?> literalExpression = variableExpression.interpret(instancesBinding);

                if (literalExpression instanceof ListLiteral) {
                    values.addAll(((ListLiteral) literalExpression).getValue());
                } else {
                    values.add(literalExpression.getValue());
                }

                dataType = variableExpression.getType();
            } else if (expression instanceof LiteralExpression) {
                LiteralExpression<?> literalExpression = (LiteralExpression<?>) expression;
                if (literalExpression instanceof ListLiteral) {
                    values.addAll(((ListLiteral) literalExpression).getValue());
                } else {
                    values.add(literalExpression.getValue());
                }
                if (dataType == null || toDataType(dataType).equals(DataType.NullType)) {
                    dataType = literalExpression.getType();
                }
            }


        }


        ListLiteral listLiteral = new ListLiteral(values, dataType);
        if (logger.isDebugEnabled()) {
            logger.debug("List Literal Expression : {} [{}]", listLiteral.getType(), listLiteral.getValue());
        }
        return listLiteral;
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> v) {
        return v.visit(this);
    }

    public boolean isEmpty() {
        return rightOperand.isEmpty();
    }

    public Integer getSize() {
        return rightOperand.size();
    }

    @Override
    public String toString() {

        StringBuilder stringBuilder = new StringBuilder();
        stringBuilder.append("[");
        Iterator<Expression> iterator = rightOperand.iterator();

        while (iterator.hasNext()) {
            stringBuilder.append(iterator.next().toString());
            if (iterator.hasNext()) {
                stringBuilder.append(", ");
            }
        }
        stringBuilder.append("]");

        return stringBuilder.toString();


    }

    public List<Expression> getRightListOperand() {
        return rightOperand;
    }

    public void setRightListOperand(List<Expression> rightOperand) {
        this.rightOperand = rightOperand;
    }
}


