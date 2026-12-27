package org.dvare.expression.operation.list;

import org.dvare.binding.model.ContextsBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.Expression;
import org.dvare.expression.datatype.DataType;
import org.dvare.expression.datatype.DataTypeExpression;
import org.dvare.expression.datatype.ListType;
import org.dvare.expression.literal.ListLiteral;
import org.dvare.util.DataTypeMapping;
import org.dvare.util.Pair;
import org.dvare.util.Triple;
import org.dvare.util.Tuple;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;

enum TupleFieldPosition {
    FIRST, MIDDLE, LAST;

    /** Keep the column type for projections of empty lists, such as filtered product codes. */
    Class<? extends DataTypeExpression> declaredType(Expression source, ContextsBinding contexts) {
        Collection<DataType> types = TupleSchema.fields(source, contexts).values();
        if (types.isEmpty() || this == MIDDLE && types.size() != 3) {
            return null;
        }
        DataType type = fieldAtPosition(types);
        return type == null ? null : DataTypeMapping.getDataTypeClass(type);
    }

    ListLiteral project(List<?> rows, Class<? extends DataTypeExpression> declaredType)
            throws InterpretException {
        List<Object> fields = new ArrayList<>(rows.size());
        Class<? extends DataTypeExpression> fieldType = declaredType;
        for (Object row : rows) {
            if (row == null) {
                fields.add(null);
                continue;
            }
            Object value = readField(row);
            fields.add(value);
            if (fieldType == null && value != null) {
                DataType type = DataTypeMapping.getTypeMapping(value.getClass());
                if (type != null) {
                    fieldType = DataTypeMapping.getDataTypeClass(type);
                }
            }
        }
        return new ListLiteral(fields, fieldType == null ? ListType.class : fieldType);
    }

    Object readField(Object row) throws InterpretException {
        if (row instanceof Tuple tuple && !tuple.fields().isEmpty() && this != MIDDLE) {
            return fieldAtPosition(tuple.fields().values());
        }
        if (row instanceof Pair<?, ?> pair && this != MIDDLE) {
            return this == FIRST ? pair.getLeft() : pair.getRight();
        }
        if (row instanceof Triple<?, ?, ?> triple) {
            return switch (this) {
                case FIRST -> triple.getLeft();
                case MIDDLE -> triple.getMiddle();
                case LAST -> triple.getRight();
            };
        }
        throw new InterpretException("Row does not contain the requested " + name().toLowerCase(java.util.Locale.ROOT) + " field");
    }

    private <T> T fieldAtPosition(Collection<T> fields) {
        Iterator<T> iterator = fields.iterator();
        T value = iterator.next();
        if (this == MIDDLE) {
            return iterator.next();
        }
        if (this == LAST) {
            while (iterator.hasNext()) {
                value = iterator.next();
            }
        }
        return value;
    }
}
