package org.dvare.expression.operation.list;

import org.dvare.annotations.Operation;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.datatype.DataTypeExpression;
import org.dvare.expression.datatype.TupleType;
import org.dvare.expression.literal.ListLiteral;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.literal.NullLiteral;
import org.dvare.expression.operation.ListOperationExpression;
import org.dvare.expression.operation.OperationType;
import org.dvare.util.DataTypeMapping;

import java.util.List;
import java.util.Stack;

/**
 * @author Muhammad Hammad
 * @since 2016-06-30
 */
@Operation(type = OperationType.KEYS)
public class KeysOperation extends ListOperationExpression {

    private Class<? extends DataTypeExpression> tupleKeyType;

    public KeysOperation() {
        super(OperationType.KEYS);
    }


    @Override
    public Integer findNextExpression(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts)
            throws ExpressionParseException {
        if (TupleSchema.isList(leftOperand)) {
            tupleKeyType = TupleFieldPosition.FIRST.declaredType(TupleSchema.fields(leftOperand, contexts).values());
        }
        return super.findNextExpression(tokens, pos, stack, contexts);
    }

    public void copyTupleKeyTypeFrom(KeysOperation source) {
        tupleKeyType = source.tupleKeyType;
    }

    @Override
    public LiteralExpression<?> interpret(InstancesBinding instancesBinding) throws InterpretException {

        List<?> pairs = extractValues(instancesBinding, leftOperand);

        if (pairs != null && dataTypeExpression == TupleType.class) {
            return TupleFieldPosition.FIRST.project(pairs, tupleKeyType);
        }

        if (pairs != null && (isPairList(pairs) || isTripleList(pairs))) {
            return TupleFieldPosition.FIRST.projectLegacyRows(pairs, dataTypeExpression);
        }
        return new NullLiteral<>();
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> v) {
        return v.visit(this);
    }

}
