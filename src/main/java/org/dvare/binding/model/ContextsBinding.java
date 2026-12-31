package org.dvare.binding.model;


import org.dvare.parser.ExpressionParser;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author Muhammad Hammad
 * @since 2016-06-30
 */
public class ContextsBinding {


    private Map<String, TypeBinding> contexts = new HashMap<>();
    private final List<Integer> offsets;

    public ContextsBinding() {
        this(List.of());
    }

    /** Track source offsets while parsing a rule or function library. */
    public ContextsBinding(List<Integer> offsets) {
        this.offsets = offsets;
    }

    /** A private scope keeps the same source positions. */
    public ContextsBinding nestedScope() {
        return new ContextsBinding(offsets);
    }

    /** A sliced argument shares declarations but starts at a later token. */
    public ContextsBinding argument(int start) {
        if (offsets.isEmpty() || start == 0) {
            return this;
        }
        ContextsBinding argument = new ContextsBinding(offsets.subList(start, offsets.size()));
        argument.contexts = contexts;
        return argument;
    }

    /** Return the original character offset, or -1 for standalone token arrays. */
    public int position(int token) {
        return token >= 0 && token < offsets.size() ? offsets.get(token) : -1;
    }


    public void addContext(String name, String types) {
        if (name != null) {
            contexts.put(name, ExpressionParser.translate(types));
        }
    }


    public void addContext(String name, Map<String, String> types) {
        if (name != null) {
            contexts.put(name, ExpressionParser.translate(types));
        }
    }


    public void addContext(String name, Class<?> types) {
        if (name != null) {
            contexts.put(name, ExpressionParser.translate(types));
        }
    }


    public void addContext(String name, TypeBinding typeBinding) {
        if (name != null) {
            contexts.put(name, typeBinding);
        }
    }


    public TypeBinding getContext(String name) {
        if (contexts.containsKey(name)) {
            return contexts.get(name);
        }
        return null;
    }


    public List<String> getContextNames() {
        return new ArrayList<>(contexts.keySet());

    }

    public void removeContext(String name) {
        contexts.remove(name);

    }


    public Map<String, TypeBinding> getContexts() {
        return contexts;
    }

    public void setContexts(Map<String, TypeBinding> contexts) {
        this.contexts = contexts;
    }
}
