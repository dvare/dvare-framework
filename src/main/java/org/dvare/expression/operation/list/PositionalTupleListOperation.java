package org.dvare.expression.operation.list;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.dvare.expression.datatype.DataTypeExpression;
import org.dvare.expression.literal.ListLiteral;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.literal.NullLiteral;
import org.dvare.expression.operation.AggregationOperationExpression;
import org.dvare.expression.operation.OperationType;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Stack;

/** Builds fixed-width rows by taking one item from each input column. */
abstract class PositionalTupleListOperation extends AggregationOperationExpression {
    private final int width;
    private final Class<? extends DataTypeExpression> rowType;

    PositionalTupleListOperation(OperationType operationType, int width, Class<? extends DataTypeExpression> rowType) {
        super(operationType);
        this.width = width;
        this.rowType = rowType;
    }

    @Override
    public Integer parse(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts)
            throws ExpressionParseException {
        int end = findNextExpression(tokens, pos + 1, stack, contexts);
        if (rightOperand.size() != width) {
            throw new ExpressionParseException(getSymbols().get(0) + " requires " + width + " arguments");
        }
        stack.push(this);
        return end;
    }

    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        if (rightOperand.size() != width) {
            return new NullLiteral<>();
        }
        List<Iterator<?>> columns = new ArrayList<>(width);
        for (Expression operand : rightOperand) {
            ValuesOperation values = new ValuesOperation();
            values.setLeftOperand(operand);
            if (!(values.interpret(instances) instanceof ListLiteral column)) {
                return new NullLiteral<>();
            }
            columns.add(column.getValue().iterator());
        }
        List<Object> rows = new ArrayList<>();
        while (columns.stream().allMatch(Iterator::hasNext)) {
            List<Object> fields = new ArrayList<>(width);
            for (Iterator<?> column : columns) {
                fields.add(column.next());
            }
            rows.add(buildRow(fields));
        }
        return new ListLiteral(rows, rowType);
    }

    protected abstract Object buildRow(List<Object> fields);
}
