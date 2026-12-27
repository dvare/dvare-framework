package org.dvare.util;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** A row of named values in declaration order. */
public record Tuple(Map<String, Object> fields) {
    public Tuple {
        fields = Collections.unmodifiableMap(new LinkedHashMap<>(fields));
    }

    public Object get(String name) {
        if (!fields.containsKey(name)) {
            throw new IllegalArgumentException("Unknown tuple field: " + name);
        }
        return fields.get(name);
    }
}
