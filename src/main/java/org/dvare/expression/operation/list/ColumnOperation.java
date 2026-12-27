package org.dvare.expression.operation.list;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.dvare.expression.datatype.DataTypeExpression;
import org.dvare.expression.datatype.PairType;
import org.dvare.expression.datatype.TripleType;
import org.dvare.expression.datatype.TupleType;
import org.dvare.expression.literal.ListLiteral;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.literal.NullLiteral;
import org.dvare.expression.operation.ListOperationExpression;
import org.dvare.expression.operation.OperationType;

import java.util.List;
import java.util.Stack;

/** Select a column, then apply optional inclusion and exclusion predicates to its values. */
abstract class ColumnOperation extends ListOperationExpression {
    private final TupleFieldPosition position;
    private Class<? extends DataTypeExpression> fieldType;

    ColumnOperation(OperationType operation, TupleFieldPosition position) {
        super(operation);
        this.position = position;
    }

    @Override
    public Integer findNextExpression(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts)
            throws ExpressionParseException {
        fieldType = position.declaredType(leftOperand, contexts);
        int end = super.findNextExpression(tokens, pos, stack, contexts);
        if (rightOperand.size() > 2) {
            throw new ExpressionParseException(getSymbols().get(0) + " accepts at most two predicates").atToken(pos);
        }
        return end;
    }

    public void copyFieldTypeFrom(ColumnOperation source) {
        fieldType = source.fieldType;
    }

    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        List<?> values = extractValues(instances, leftOperand);
        if (values == null) {
            return new NullLiteral<>();
        }
        boolean triple = dataTypeExpression == TripleType.class || !values.isEmpty() && isTripleList(values);
        boolean row = triple || dataTypeExpression == TupleType.class || dataTypeExpression == PairType.class
                || !values.isEmpty() && isPairList(values);
        if (row && (position != TupleFieldPosition.MIDDLE || triple)) {
            ListLiteral column = position.project(values, fieldType);
            values = column.getValue();
            dataTypeExpression = column.getType();
        } else if (operationType != OperationType.VALUES) {
            return new NullLiteral<>();
        }
        if (rightOperand.size() == 1) {
            values = includedFilter(rightOperand.get(0), instances, values);
        } else if (rightOperand.size() == 2) {
            values = excludedFilter(rightOperand.get(0), rightOperand.get(1), instances, values);
        }
        return new ListLiteral(values, dataTypeExpression);
    }
}
