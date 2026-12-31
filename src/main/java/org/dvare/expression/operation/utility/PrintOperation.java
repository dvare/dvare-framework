package org.dvare.expression.operation.utility;

import org.dvare.annotations.Operation;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.datatype.DataType;
import org.dvare.expression.literal.ListLiteral;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.literal.NullLiteral;
import org.dvare.expression.operation.ChainOperationExpression;
import org.dvare.expression.operation.OperationType;
import org.dvare.expression.operation.list.TupleArguments;
import org.dvare.parser.ExpressionParser;
import org.dvare.util.TrimString;

import java.util.List;
import java.util.Stack;

/** Observe an expression once and return its original value. */
@Operation(type = OperationType.PRINT)
public class PrintOperation extends ChainOperationExpression {
    private String label;
    private boolean chained;
    private int position = -1;

    public PrintOperation() {
        super(OperationType.PRINT);
    }

    /** Preserve the label and source location when a visitor copies the operand. */
    public PrintOperation copyMetadata() {
        PrintOperation copy = new PrintOperation();
        copy.label = label;
        copy.chained = chained;
        copy.position = position;
        return copy;
    }

    /** Parse print(value), print('label', value) or value -> debug('label'). */
    @Override
    public Integer parse(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts)
            throws ExpressionParseException {
        int opening = "(".equals(tokens[pos]) ? pos : pos + 1;
        position = contexts.position(opening - 1);
        TupleArguments.Call call = TupleArguments.read(tokens, opening);
        List<TupleArguments.Argument> args = call.arguments();
        // IF branches and statement separators can leave a bare field outside the operand stack.
        int previous = opening - 2;
        boolean bareOperand = previous >= 0 && !configurationRegistry.isOperationSymbol(tokens[previous]);
        chained = "debug".equals(tokens[opening - 1]) && (bareOperand || !stack.isEmpty());
        int required = chained ? 0 : 1;
        if (args.size() < required || args.size() > required + 1) {
            throw new ExpressionParseException(chained ? "Expected debug() or debug('label')"
                    : "Expected print(value) or print('label', value)").atToken(opening);
        }
        if (args.size() > required) {
            TupleArguments.Argument first = args.get(0);
            String token = tokens[first.start()];
            if (first.end() != first.start() + 1 || !token.startsWith("'") || !token.endsWith("'")) {
                throw new ExpressionParseException("Expected a quoted debug label").atToken(first.start());
            }
            label = TrimString.trim(token);
        }
        if (chained) {
            leftOperand = stack.isEmpty()
                    ? buildExpression(tokens[previous], contexts, previous, tokens)
                    : stack.pop();
        } else {
            TupleArguments.Argument value = args.get(args.size() - 1);
            leftOperand = new ExpressionParser(configurationRegistry)
                    .parseArgument(tokens, value.start(), value.end(), contexts);
        }
        stack.push(this);
        return call.end();
    }

    /** Recording happens after evaluation so disabled debugging never skips an operand. */
    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        if (leftOperand == null) {
            return new NullLiteral<>();
        }
        LiteralExpression<?> value = leftOperand.interpret(instances);
        if (instances.debugTrace().active()) {
            observe(instances, value);
        }
        return value;
    }

    /** Record an already evaluated value, including a column collected by an aggregate. */
    public void observe(InstancesBinding instances, LiteralExpression<?> value) {
        Class<?> result = value instanceof ListLiteral list ? list.getListType() : value.getType();
        DataType type = result == null ? DataType.UnknownType : toDataType(result);
        instances.debugTrace().record(label, leftOperand.toString().trim(), value.getValue(), type, position);
    }

    /** Render a call that can be parsed again with the same label. */
    @Override
    public String toString() {
        String text = leftOperand == null ? "" : leftOperand.toString().trim();
        String quoted = label == null ? "" : "'" + label + "'";
        return chained ? text + " -> debug(" + quoted + ")"
                : "print(" + (label == null ? "" : quoted + ", ") + text + ")";
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
