package org.dvare.parser;

import org.dvare.binding.model.ContextsBinding;
import org.dvare.binding.model.TypeBinding;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.exceptions.parser.IllegalLiteralException;

import java.util.Collection;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/** Suggest names from the current parse scope without inspecting runtime values. */
public final class NameDiagnostics {
    private NameDiagnostics() {}

    /** Keep qualified suggestions within the requested context, such as order.units. */
    static IllegalLiteralException describe(IllegalLiteralException error, ContextsBinding contexts) {
        String name = error.getLiteralName();
        if (name == null || !name.matches("[a-zA-Z_][a-zA-Z_0-9.]*")) {
            return error;
        }
        Set<String> fields = new TreeSet<>();
        int dot = name.indexOf('.');
        if (dot >= 0) {
            String context = name.substring(0, dot);
            TypeBinding types = contexts.getContext(context);
            if (types != null) {
                types.keySet().forEach(key -> fields.add(context + "." + key));
            }
        } else {
            contexts.getContexts().values().forEach(types -> fields.addAll(types.keySet()));
        }
        if (fields.isEmpty()) {
            return error;
        }
        IllegalLiteralException detailed = new IllegalLiteralException(name, message(name, fields), error);
        detailed.atToken(error.tokenIndexOr(0));
        return detailed;
    }

    public static ExpressionParseException unknownField(String name, Collection<String> fields, int index) {
        return new ExpressionParseException(message(name, new TreeSet<>(fields))).atToken(index);
    }

    /** Suggest only a unique close match and keep the available names in a stable order. */
    private static String message(String name, Set<String> fields) {
        String best = null;
        int threshold = name.length() <= 3 ? 1 : 2;
        for (String field : fields) {
            if (field.length() > 128 || name.length() > 128 || Math.abs(field.length() - name.length()) > threshold) {
                continue;
            }
            int distance = distance(name.toLowerCase(Locale.ROOT), field.toLowerCase(Locale.ROOT));
            if (distance < threshold || distance == threshold && best == null) {
                best = field;
                threshold = distance;
            } else if (distance == threshold) {
                best = "";
            }
        }
        String hint = best == null || best.isEmpty() ? "" : " Did you mean '" + best + "'?";
        return "Unknown field '" + name + "'." + hint + " Available fields: " + String.join(", ", fields);
    }

    /** Compute edit distance with a single row of working storage. */
    private static int distance(String first, String second) {
        int[] row = new int[second.length() + 1];
        for (int j = 0; j < row.length; j++) {
            row[j] = j;
        }
        for (int i = 1; i <= first.length(); i++) {
            int diagonal = row[0];
            row[0] = i;
            for (int j = 1; j < row.length; j++) {
                int previous = row[j];
                int substitution = diagonal + (first.charAt(i - 1) == second.charAt(j - 1) ? 0 : 1);
                row[j] = Math.min(substitution, 1 + Math.min(previous, row[j - 1]));
                diagonal = previous;
            }
        }
        return row[second.length()];
    }
}
