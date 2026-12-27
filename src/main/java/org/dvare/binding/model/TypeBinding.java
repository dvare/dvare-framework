package org.dvare.binding.model;


import org.dvare.expression.datatype.DataType;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * @author Muhammad Hammad
 * @since 2016-06-30
 */
public class TypeBinding extends LinkedHashMap<String, Object> {

    private final Map<String, Map<String, DataType>> tupleFields = new LinkedHashMap<>();

    public Map<String, DataType> getTupleFields(String name) {
        return tupleFields.getOrDefault(name, Map.of());
    }

    public void setTupleFields(String name, Map<String, DataType> fields) {
        tupleFields.put(name, fields);
    }

    public TypeBinding() {
    }

    public TypeBinding(Map<String, Object> types) {
        if (types != null) {
            putAll(types);
            if (types instanceof TypeBinding binding) {
                tupleFields.putAll(binding.tupleFields);
            }
        }
    }

    public Object getDataType(String name) {
        if (get(name) instanceof String) {
            return DataType.valueOf((String) get(name));
        }
        return get(name);
    }

    public void addTypes(String name, Object type) {
        put(name, type);
    }


    /*Getter and Setters*/

    public Map<String, Object> getTypes() {
        return this;
    }

    public void setTypes(Map<String, Object> types) {
        if (types != null) {
            putAll(types);
        }
    }


}
