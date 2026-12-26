package org.dvare.expression.operation.list;

import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.datatype.DataType;
import org.dvare.expression.datatype.DataTypeExpression;
import org.dvare.expression.datatype.ListType;
import org.dvare.expression.literal.ListLiteral;
import org.dvare.util.DataTypeMapping;
import org.dvare.util.Tuple;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;

enum TupleFieldPosition {
    FIRST, LAST;

    Class<? extends DataTypeExpression> declaredType(Collection<DataType> types) {
        return types.isEmpty() ? null : DataTypeMapping.getDataTypeClass(fieldAtPosition(types));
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
            if (!(row instanceof Tuple tuple) || tuple.fields().isEmpty()) {
                throw new InterpretException("Expected a tuple row with at least one field");
            }
            Object value = fieldAtPosition(tuple.fields().values());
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

    private <T> T fieldAtPosition(Collection<T> fields) {
        Iterator<T> iterator = fields.iterator();
        T value = iterator.next();
        if (this == LAST) {
            while (iterator.hasNext()) {
                value = iterator.next();
            }
        }
        return value;
    }
}
