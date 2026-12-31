package org.dvare.expression.operation.utility;

import org.dvare.binding.data.DataRow;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.RuleProgram.Definition;
import org.dvare.expression.RuleProgram.Parameter;
import org.dvare.expression.datatype.DataType;
import org.dvare.expression.literal.ListLiteral;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.operation.ChainOperationExpression;
import org.dvare.expression.operation.OperationType;
import org.dvare.expression.operation.list.TupleArguments;
import org.dvare.expression.operation.list.TupleSchema;
import org.dvare.parser.ExpressionParser;

import java.util.Stack;
import java.util.stream.Collectors;

public final class RuleCall extends ChainOperationExpression {
    private final Definition definition;

    public RuleCall(Definition definition) {
        super(OperationType.FUNCTION);
        this.definition = definition;
    }

    public Definition definition() {
        return definition;
    }

    @Override
    public Integer parse(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts)
            throws ExpressionParseException {
        int opening = "(".equals(tokens[pos]) ? pos : pos + 1;
        TupleArguments.Call call = TupleArguments.read(tokens, opening);
        if (call.arguments().size() != definition.parameters().size()) {
            throw new ExpressionParseException(definition.name() + " expects " + definition.parameters().size()
                    + " arguments").atToken(opening);
        }
        ExpressionParser parser = new ExpressionParser(configurationRegistry);
        for (TupleArguments.Argument argument : call.arguments()) {
            Expression value = parser.parseArgument(tokens, argument.start(), argument.end(), contexts);
            Parameter parameter = definition.parameters().get(rightOperand.size());
            DataType actual = TupleSchema.inferredType(value, contexts);
            if (actual != null && actual != DataType.NullType && actual != parameter.type()
                    && !parameter.type().name().endsWith("ListType")) {
                throw new ExpressionParseException(parameter.name() + " expects " + parameter.type()).atToken(argument.start());
            }
            rightOperand.add(value);
        }
        stack.push(this);
        return call.end();
    }

    /** Evaluate each argument exactly once in the caller, then execute with fresh parameters. */
    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        DataRow arguments = new DataRow();
        for (int i = 0; i < rightOperand.size(); i++) {
            Parameter parameter = definition.parameters().get(i);
            LiteralExpression<?> value = rightOperand.get(i).interpret(instances);
            DataType actual = toDataType(value instanceof ListLiteral list ? list.getListType() : value.getType());
            if (value.getValue() != null && actual != parameter.type()) {
                throw new InterpretException(parameter.name() + " expects " + parameter.type());
            }
            arguments.addData(parameter.name(), value.getValue());
        }
        InstancesBinding local = instances.functionScope();
        local.addInstance("self", arguments);
        // Visitor copies may share a body with mutable variable nodes.
        synchronized (definition.body()) {
            return definition.body().interpret(local);
        }
    }

    @Override
    public String toString() {
        return definition.name() + rightOperand.stream().map(Object::toString).collect(Collectors.joining(", ", "(", ")"));
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
