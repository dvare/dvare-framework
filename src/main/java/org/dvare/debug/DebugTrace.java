package org.dvare.debug;

import org.dvare.binding.data.DataRow;
import org.dvare.expression.datatype.DataType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** One evaluation owns its trace. Nested calls and iterations share the caller's trace. */
public final class DebugTrace {
    private static final Logger LOGGER = LoggerFactory.getLogger(DebugTrace.class);
    private final DebugOptions options;
    private final Consumer<DebugEvent> listener;
    private final Map<String, Object> instances;
    private final List<DebugEvent> events = new ArrayList<>();
    private DataRow ownedLog;

    /** Connect the trace to the caller's legacy log context. */
    public DebugTrace(Map<String, Object> instances, DebugOptions options, Consumer<DebugEvent> listener) {
        this.instances = instances;
        this.options = options;
        this.listener = listener;
    }

    /** Remove only the log created by this evaluation, preserving caller-supplied contexts. */
    public void resetLog() {
        if (ownedLog != null && instances.get("log") == ownedLog) {
            instances.remove("log");
        }
    }

    /** Skip formatting when no output is requested. */
    public boolean active() {
        return options.captureLog() || events.size() < options.maxEvents();
    }

    /** Return a stable view of the history accumulated so far. */
    public List<DebugEvent> events() {
        return List.copyOf(events);
    }

    /** Apply masking before writing to any destination, including the legacy log. */
    public void record(String label, String expression, Object value, DataType type, int position) {
        String key = label == null ? expression : label;
        boolean masked = options.maskedLabels().contains(key) || options.maskedLabels().contains(expression);
        Object output = masked ? "***" : snapshot(value);
        if (options.captureLog()) {
            Object log = instances.get("log");
            if (log == null) {
                ownedLog = new DataRow();
                instances.put("log", ownedLog);
                log = ownedLog;
            }
            if (log instanceof DataRow row) {
                row.put(limit(key), output);
            }
        }
        if (events.size() >= options.maxEvents()) {
            return;
        }
        DebugEvent event = new DebugEvent(limit(key), masked ? "***" : limit(expression), output, type, position);
        events.add(event);
        if (options.logging()) {
            LOGGER.debug("{} = {}", event.label(), output);
        }
        if (listener != null) {
            try {
                listener.accept(event);
            } catch (RuntimeException ignored) {
                LOGGER.debug("Debug listener failed at position {}", position);
            }
        }
    }

    /** Copy list values so consumers cannot modify a rule's input through an event. */
    private Object snapshot(Object value) {
        if (options.equals(DebugOptions.LEGACY) || value == null) {
            return value;
        }
        if (value instanceof List<?> items) {
            List<Object> copy = new ArrayList<>();
            for (Object item : items) {
                if (copy.size() == options.maxItems()) {
                    copy.add("…");
                    break;
                }
                copy.add(snapshot(item));
            }
            return Collections.unmodifiableList(copy);
        }
        if (value instanceof Number || value instanceof Boolean || value instanceof java.time.temporal.Temporal) {
            return value;
        }
        return limit(String.valueOf(value));
    }

    /** Bound the displayed length of a label, expression or string value. */
    private String limit(String text) {
        int length = options.maxLength();
        if (text.length() <= length) {
            return text;
        }
        return length == 0 ? "" : text.substring(0, length - 1) + "…";
    }
}
