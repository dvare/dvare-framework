package org.dvare.util;

import org.dvare.binding.model.TypeBinding;
import org.dvare.expression.datatype.DataType;
import org.dvare.parser.ExpressionParser;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Iterator;

/**
 * @author Muhammad Hammad
 * @since 2016-06-30
 */
public class TypeFinder {
    public static DataType findType(String name, TypeBinding typeBinding) {
        if (name.contains("?.")) {
            if (!name.matches("[a-zA-Z_][a-zA-Z_0-9]*(?:[?]?[.][a-zA-Z_][a-zA-Z_0-9]*)+")) {
                return null;
            }
            name = name.replace("?.", ".");
        }
        DataType variableType = null;
        int separator = name.indexOf('.');
        if (separator >= 0 && typeBinding.getDataType(name.substring(0, separator)) == DataType.TupleType) {
            return typeBinding.getTupleFields(name.substring(0, separator)).get(name.substring(separator + 1));
        }
        if (name.contains(".")) {

            String[] fields = name.split("\\.");

            Iterator<String> iterator = Arrays.asList(fields).iterator();

            TypeBinding childType = typeBinding;
            while (iterator.hasNext()) {
                String field = iterator.next();

                if (iterator.hasNext()) {

                    Object newType = childType.getDataType(field);
                    if (newType instanceof TypeBinding) {
                        childType = (TypeBinding) newType;
                    } else if (newType instanceof Class) {

                        childType = ExpressionParser.translate((Class<?>) newType);
                    } else {
                        return null;
                    }


                } else {


                    Object newType = childType.getDataType(field);
                    if (newType instanceof DataType) {
                        variableType = (DataType) newType;
                    }
                }

            }


        } else {

            Object newType = typeBinding.getDataType(name);
            if (newType instanceof DataType) {

                variableType = (DataType) newType;
            }
        }
        return variableType;
    }


    private static DataType findType(String name, Class<?> type) {
        DataType variableType = null;
        if (name.contains(".")) {

            String[] fields = name.split("\\.");

            Iterator<String> iterator = Arrays.asList(fields).iterator();

            Class<?> childType = type;
            while (iterator.hasNext()) {
                String field = iterator.next();

                if (iterator.hasNext()) {

                    Field newType = ClassUtils.getDeclaredField(childType, field, true);
                    childType = newType.getType();

                } else {
                    Field newType = ClassUtils.getDeclaredField(childType, field, true);
                    if (newType != null) {
                        variableType = typeMapping(newType.getType());
                    }
                }

            }


        } else {

            Field newType = ClassUtils.getDeclaredField(type, name, true);
            if (newType != null) {
                variableType = typeMapping(newType.getType());

            }
        }
        return variableType;
    }


    private static DataType typeMapping(Class<?> type) {

        String simpleName = type.getSimpleName();

        if (simpleName.equals("int")) {
            return DataType.IntegerType;
        }

        simpleName = simpleName.substring(0, 1).toUpperCase() +
                simpleName.substring(1).toLowerCase();
        simpleName = simpleName + "Type";

        return DataType.valueOf(simpleName);

    }
}
