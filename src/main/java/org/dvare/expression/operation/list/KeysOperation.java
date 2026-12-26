package org.dvare.expression.operation.list;

import org.dvare.annotations.Operation;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.datatype.DataType;
import org.dvare.expression.datatype.DataTypeExpression;
import org.dvare.expression.datatype.ListType;
import org.dvare.expression.datatype.TupleType;
import org.dvare.expression.literal.ListLiteral;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.literal.NullLiteral;
import org.dvare.expression.operation.ListOperationExpression;
import org.dvare.expression.operation.OperationType;
import org.dvare.util.DataTypeMapping;
import org.dvare.util.Pair;
import org.dvare.util.Triple;
import org.dvare.util.Tuple;

import java.util.ArrayList;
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
            tupleKeyType = TupleSchema.fields(leftOperand, contexts).values().stream().findFirst()
                    .map(DataTypeMapping::getDataTypeClass)
                    .orElse(null);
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
            return extractTupleKeys(pairs);
        }

        if (pairs != null && isPairList(pairs)) {
            List<?> pairKeys = extractPairKeys(pairs);
            return new ListLiteral(pairKeys, dataTypeExpression);
        } else if (pairs != null && isTripleList(pairs)) {
            List<?> triplesKeys = extractTripleKeys(pairs);
            return new ListLiteral(triplesKeys, dataTypeExpression);
        }

        return new NullLiteral<>();
    }


    private ListLiteral extractTupleKeys(List<?> rows) throws InterpretException {
        List<Object> keys = new ArrayList<>(rows.size());
        Class<? extends DataTypeExpression> keyType = tupleKeyType;
        for (Object row : rows) {
            if (row == null) {
                keys.add(null);
                continue;
            }
            if (!(row instanceof Tuple tuple) || tuple.fields().isEmpty()) {
                throw new InterpretException("keys() requires tuple rows with at least one field");
            }
            Object key = tuple.fields().values().iterator().next();
            keys.add(key);
            if (keyType == null && key != null) {
                DataType type = DataTypeMapping.getTypeMapping(key.getClass());
                if (type != null) {
                    keyType = DataTypeMapping.getDataTypeClass(type);
                }
            }
        }
        return new ListLiteral(keys, keyType == null ? ListType.class : keyType);
    }

    private List<Object> extractPairKeys(List<?> pairList) throws InterpretException {
        List<Object> pairKeys = new ArrayList<>();
        if (pairList != null && !pairList.isEmpty()) {
            dataTypeExpression = null;
            for (Object pairObject : pairList) {
                if (pairObject instanceof Pair<?, ?>) {
                    Pair<?, ?> pair = (Pair<?, ?>) pairObject;
                    if (dataTypeExpression == null && pair.getKey() != null) {
                        DataType dataType = DataTypeMapping.getTypeMapping(pair.getKey().getClass());
                        dataTypeExpression = DataTypeMapping.getDataTypeClass(dataType);
                    }
                    pairKeys.add(pair.getKey());
                }
            }
        }
        return pairKeys;
    }


    private List<Object> extractTripleKeys(List<?> triplesList) throws InterpretException {
        List<Object> pairKeys = new ArrayList<>();
        if (triplesList != null && !triplesList.isEmpty()) {
            dataTypeExpression = null;
            for (Object tripleObject : triplesList) {
                if (tripleObject instanceof Triple<?, ?, ?>) {
                    Triple<?, ?, ?> triple = (Triple<?, ?, ?>) tripleObject;
                    if (dataTypeExpression == null && triple.getLeft() != null) {
                        DataType dataType = DataTypeMapping.getTypeMapping(triple.getLeft().getClass());
                        dataTypeExpression = DataTypeMapping.getDataTypeClass(dataType);
                    }
                    pairKeys.add(triple.getLeft());
                }
            }
        }
        return pairKeys;
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> v) {
        return v.visit(this);
    }

}
